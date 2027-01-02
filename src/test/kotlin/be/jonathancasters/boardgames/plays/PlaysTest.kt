package be.jonathancasters.boardgames.plays

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.mock.web.MockMultipartFile
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart
import java.io.File
import java.time.Duration
import java.time.LocalDate
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals

/** The test clock starts on 10 January 2027 at 20:00 in Brussels. */
class PlaysTest : AppTest() {
    @Autowired
    lateinit var plays: Plays

    private val browser by lazy { ownerBrowser() }
    private val today = LocalDate.of(2027, 1, 10)

    private fun log(game: Long, date: String, vararg fields: Pair<String, String>) =
        browser.post("/games/$game/plays", "date" to date, *fields)

    private fun summary(game: Long) = plays.summaries()[game]

    @Test
    @Covers("play-tracking / Played today")
    fun `asks who played and with what, and offers a way back`() {
        val everdell = game("Everdell")
        val (pearlbrook, anna) = expansion(everdell, "Pearlbrook") to friend("Anna")
        val question = browser.get("/games/$everdell").contentAsString.substringAfter("<dialog").substringBefore("</dialog>")
        listOf("Anna", "Pearlbrook", "value=\"2027-01-10\"").forEach { assertContains(question, it) }

        assertContains(browser.get(log(everdell, "2027-01-10", "players" to "${anna.id}", "expansions" to "$pearlbrook").redirectedUrl!!).contentAsString, "Undo")
        val play = plays.of(everdell).single()
        assertEquals(PlayDetails(today, 1, setOf(pearlbrook), setOf(anna.id)), play.details)
        val page = browser.get("/games/$everdell?logged=${play.id}").contentAsString
        assertContains(page, "once, on 10 Jan 2027")
        assertContains(page, "Undo")

        browser.post("/plays/${play.id}/delete")
        assertEquals(null, summary(everdell))
    }

    @Test
    @Covers("play-tracking / Accidental double tap")
    fun `a quick second tap does not count`() {
        val azul = game()
        repeat(2) { log(azul, "2027-01-10") }
        assertEquals(1, summary(azul)?.count)
        log(azul, "2027-01-02")
        clock.forward(Duration.ofSeconds(10))
        log(azul, "2027-01-10")
        assertEquals(3, summary(azul)?.count)

        val root = game("Root")
        (1..8).toList().parallelStream().forEach { plays.add(root, PlayDetails(today)) }
        assertEquals(1, summary(root)?.count)
    }

    @Test
    @Covers("play-tracking / Photo of the table", "play-tracking / Photo with a location")
    fun `friends see the table, but not where it stands`() {
        val azul = game()
        val taken = File("src/test/resources/table-with-location.jpg").readBytes()
        assertContains(String(taken, Charsets.ISO_8859_1), "Exif")
        logWithPhoto(azul, taken)

        val play = plays.of(azul).single()
        val phone = browserOf(friend())
        val address = photosOn(phone.get("/games/$azul").contentAsString).single()
        val photo = phone.get(address)
        assertEquals("image/jpeg", photo.contentType)
        assertFalse("Exif" in String(photo.contentAsByteArray, Charsets.ISO_8859_1))
        val image = ImageIO.read(photo.contentAsByteArray.inputStream())
        assertEquals(1200 to 1600, image.width to image.height, "a photo on its side is turned upright and made smaller")

        clock.forward(Duration.ofMinutes(1))
        browser.post("/plays/${play.id}", "date" to "2027-01-10", "times" to "2")
        assertEquals(listOf(address), photosOn(phone.get("/games/$azul").contentAsString))
        send("/plays/${play.id}", taken)
        assertNotEquals(address, photosOn(phone.get("/games/$azul").contentAsString).single())

        browser.post("/plays/${play.id}", "date" to "2027-01-10", "removePhoto" to "true")
        assertEquals(404, phone.get("/plays/${play.id}/photo").status)
    }

    @Test
    @Covers("play-tracking / Not a photo")
    fun `a file that is not a photo is refused, and nothing typed is lost`() {
        val azul = game()
        val response = logWithPhoto(azul, "hello".toByteArray(), "times" to "3")
        assertEquals(422, response.status)
        assertContains(response.contentAsString, "This photo can’t be read")
        assertContains(response.contentAsString, "value=\"3\"")
        assertEquals(null, summary(azul))
    }

    @Test
    fun `the photo of a sold game is gone for friends`() {
        val azul = game()
        logWithPhoto(azul, File("src/test/resources/table-with-location.jpg").readBytes())
        browser.post("/games/$azul/status", "status" to "SOLD")
        assertEquals(404, browserOf(friend()).get("/plays/${plays.of(azul).single().id}/photo").status)
    }

    private fun photosOn(page: String) = Regex("src=\"(/plays/[^\"]+)").findAll(page).map { it.groupValues[1] }.toList()

    private fun logWithPhoto(game: Long, photo: ByteArray, vararg fields: Pair<String, String>) = send("/games/$game/plays", photo, *fields)

    private fun send(address: String, photo: ByteArray, vararg fields: Pair<String, String>) = browser.send(
        multipart(address).file(MockMultipartFile("photo", "table.jpg", "image/jpeg", photo))
            .param("date", "2027-01-10").apply { fields.forEach { (name, value) -> param(name, value) } }.with(csrf()),
    )

    @Test
    @Covers("play-tracking / Two groups in one day")
    fun `two groups on one day stay apart`() {
        val azul = game()
        val (anna, bram) = friend("Anna") to friend("Bram")
        listOf(anna, bram).forEach { log(azul, "2027-01-10", "players" to "${it.id}") }
        assertEquals(setOf(setOf(anna.id), setOf(bram.id)), plays.of(azul).map { it.details.playerIds }.toSet())
    }

    @Test
    @Covers("play-tracking / Before the start")
    fun `plays do not count before 1 January 2027`() {
        val azul = game()
        clock.forward(Duration.ofDays(-10))
        val page = browser.get("/games/$azul").contentAsString
        assertContains(page, "Counting starts on 1 January 2027")
        assertFalse("Played today" in page)
        assertEquals(422, log(azul, "2026-12-31").status)
        assertEquals(null, summary(azul))
    }

    @Test
    @Covers("play-tracking / Add an older play", "play-tracking / Future date")
    fun `an earlier day is fine, a day outside the calendar is not`() {
        val azul = game()
        log(azul, "2027-01-03")
        assertEquals(PlaySummary(1, LocalDate.of(2027, 1, 3)), summary(azul))
        log(azul, "2027-01-01")

        mapOf("2027-01-11" to "still to come", "2026-12-31" to "Plays count from 1 January 2027", "" to "Choose a day").forEach { (date, text) ->
            val response = log(azul, date, "times" to "3")
            assertEquals(422, response.status)
            assertContains(response.contentAsString, text)
            assertContains(response.contentAsString, "value=\"3\"")
        }
        assertEquals(2, summary(azul)?.count)
    }

    @Test
    fun `a new day starts at midnight in Belgium`() {
        clock.forward(Duration.ofMinutes(4 * 60 + 30))
        assertContains(browser.get("/games/${game()}").contentAsString, "value=\"2027-01-11\"")
    }

    @Test
    fun `counts from 1 to 20 plays at once`() {
        val azul = game()
        listOf("0", "21", "many").forEach { assertEquals(422, log(azul, "2027-01-05", "times" to it).status, it) }
        listOf("1", "20").forEach { log(azul, "2027-01-05", "times" to it) }
        assertEquals(21, summary(azul)?.count)
    }

    @Test
    @Covers("play-tracking / Two plays with an expansion")
    fun `expansions count along with the base game`() {
        val everdell = game("Everdell")
        val pearlbrook = expansion(everdell, "Pearlbrook")
        val other = expansion(game("Root"), "Riverfolk")
        log(everdell, "2027-01-05", "times" to "2", "expansions" to "$pearlbrook", "expansions" to "$other")
        assertEquals(listOf(2, 2, null), listOf(everdell, pearlbrook, other).map { summary(it)?.count })
        assertContains(browser.get("/games/$everdell").contentAsString, "Used 2×")
        assertEquals(404, log(pearlbrook, "2027-01-05").status)
        assertEquals(409, browser.post("/games/$pearlbrook/delete").status)
    }

    @Test
    @Covers("play-tracking / Skip players")
    fun `players are optional, and the latest players come first`() {
        val azul = game()
        val (anna, bram) = friend("Anna") to friend("Bram")
        log(azul, "2027-01-05")
        assertEquals(emptySet(), plays.of(azul).single().details.playerIds)

        log(azul, "2027-01-06", "players" to "${bram.id}", "players" to "${owner.id}")
        assertEquals(listOf(owner.id, bram.id, anna.id), plays.peopleByLastPlay().map { it.id })
    }

    @Test
    @Covers("play-tracking / Delete a mistake")
    fun `the owner sees, changes and deletes plays`() {
        val azul = game()
        val anna = friend("Anna")
        log(azul, "2027-01-08")
        log(azul, "2027-01-05", "times" to "2", "players" to "${anna.id}")
        val (latest, earlier) = plays.of(azul)
        assertEquals(listOf(8, 5), listOf(latest, earlier).map { it.details.date.dayOfMonth })
        assertContains(browser.get("/games/$azul").contentAsString, Regex("5 January 2027.*2×.*Anna", RegexOption.DOT_MATCHES_ALL))

        val form = browser.get("/plays/${earlier.id}").contentAsString
        listOf("value=\"2027-01-05\"", "value=\"2\"").forEach { assertContains(form, it) }
        assertContains(form, Regex("<input[^>]*name=\"players\"[^>]*checked[^>]*>\\s*<span>\\s*<span[^>]*>A</span>\\s*Anna|<input[^>]*checked[^>]*name=\"players\"[^>]*>\\s*<span>\\s*<span[^>]*>A</span>\\s*Anna"))
        assertContains(browser.get("/games/$azul/plays/new").contentAsString, "value=\"2027-01-10\"")

        browser.post("/plays/${latest.id}", "date" to "2027-01-09", "times" to "1", "players" to "${anna.id}")
        assertEquals(PlayDetails(LocalDate.of(2027, 1, 9), 1, emptySet(), setOf(anna.id)), plays.find(latest.id)?.details)

        browser.post("/plays/${earlier.id}/delete")
        assertEquals(1, summary(azul)?.count)
    }

    @Test
    @Covers("play-tracking / Friend joined")
    fun `friends see how often they joined themselves`() {
        val azul = game()
        val anna = friend("Anna")
        log(azul, "2027-01-05", "times" to "3", "players" to "${friend("Bram").id}")
        log(azul, "2027-01-06", "times" to "2", "players" to "${anna.id}")
        val page = browserOf(anna).get("/games/$azul").contentAsString
        assertContains(page, "5 times, last on 6 Jan 2027")
        assertContains(page, "<dt>You joined</dt><dd>2 times</dd>")
        assertFalse("You joined" in browserOf(friend("Cato")).get("/games/$azul").contentAsString)

        log(azul, "2027-01-07")
        assertContains(ownerBrowser().get("/games/$azul").contentAsString, "<dt>You joined</dt><dd>once</dd>")
    }

    @Test
    @Covers("play-tracking / Friend views a game")
    fun `friends see how often, but not who`() {
        val azul = game()
        val bram = friend("Bram")
        log(azul, "2027-01-05", "times" to "3", "players" to "${bram.id}")
        val phone = browserOf(friend("Anna"))
        val page = phone.get("/games/$azul").contentAsString
        assertContains(page, "3 times, last on 5 Jan 2027")
        assertFalse("Bram" in page)
        assertContains(phone.get("/").contentAsString, "Played 3×")
    }
}
