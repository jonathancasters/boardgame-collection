package be.jonathancasters.boardgames.plays

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import org.springframework.beans.factory.annotation.Autowired
import java.time.Duration
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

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
    fun `one tap logs a play for today, with a way back`() {
        val azul = game()
        val page = browser.get(browser.post("/games/$azul/plays/today").redirectedUrl!!).contentAsString
        val play = plays.of(azul).single()
        assertEquals(PlaySummary(1, today), summary(azul))
        assertContains(page, "once, on 10 Jan 2027")
        assertContains(page, "Undo")
        assertContains(page, "href=\"/plays/${play.id}\"")

        browser.post("/plays/${play.id}/delete")
        assertEquals(null, summary(azul))
    }

    @Test
    @Covers("play-tracking / Accidental double tap")
    fun `a quick second tap does not count`() {
        val azul = game()
        repeat(2) { browser.post("/games/$azul/plays/today") }
        assertEquals(1, summary(azul)?.count)
        clock.forward(Duration.ofSeconds(10))
        browser.post("/games/$azul/plays/today")
        assertEquals(2, summary(azul)?.count)

        val root = game("Root")
        (1..8).toList().parallelStream().forEach { plays.addOnce(root, today) }
        assertEquals(1, summary(root)?.count)
    }

    @Test
    fun `a play for another day right before does not swallow the one of today`() {
        val azul = game()
        log(azul, "2027-01-02", "times" to "3")
        browser.post("/games/$azul/plays/today")
        assertEquals(PlaySummary(4, today), summary(azul))
    }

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
        browser.post("/games/$azul/plays/today")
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
        val azul = game()
        browser.post("/games/$azul/plays/today")
        assertEquals(today.plusDays(1), summary(azul)?.last)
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
        assertEquals(404, browser.post("/games/$pearlbrook/plays/today").status)
        assertEquals(409, browser.post("/games/$pearlbrook/delete").status)
    }

    @Test
    @Covers("play-tracking / Skip players")
    fun `players are optional, and the latest players come first`() {
        val azul = game()
        val (anna, bram) = friend("Anna") to friend("Bram")
        assertEquals("/games/$azul#plays", log(azul, "2027-01-05").redirectedUrl)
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
        assertContains(form, Regex("<input[^>]*name=\"players\"[^>]*checked[^>]*><span>Anna|<input[^>]*checked[^>]*name=\"players\"[^>]*><span>Anna"))
        assertContains(browser.get("/games/$azul/plays/new").contentAsString, "value=\"2027-01-10\"")

        browser.post("/plays/${latest.id}", "date" to "2027-01-09", "times" to "1", "players" to "${anna.id}")
        assertEquals(PlayDetails(LocalDate.of(2027, 1, 9), 1, emptySet(), setOf(anna.id)), plays.find(latest.id)?.details)

        browser.post("/plays/${earlier.id}/delete")
        assertEquals(1, summary(azul)?.count)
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
