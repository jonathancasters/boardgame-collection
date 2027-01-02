package be.jonathancasters.boardgames.bgg

import arrow.core.getOrElse
import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.FakeBgg
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.Status
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import java.time.Duration
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class GameCoversTest : AppTest() {
    @Autowired
    lateinit var covers: GameCovers

    private val friend by lazy { browserOf(friend()) }

    @BeforeEach
    fun reset() {
        FakeBgg.reset()
        // Forgets what BoardGameGeek said in the previous test, and a pause after a problem
        clock.forward(Duration.ofDays(day))
        day += 40
    }

    @Test
    @Covers("game-lookup / Friend looks at the shelf", "game-lookup / Sold game")
    fun `friends see the cover on the box`() {
        FakeBgg.game(201, "Azul", cover = FakeBgg.picture("azul.png", 900, 600))
        FakeBgg.game(202, "Root", cover = null)
        val root = game(GameDetails("Root", bggId = 202))
        val azul = game(GameDetails("Azul", bggId = 201))
        val coup = game(GameDetails("Coup"))
        covers.fetchMissing()

        val shelf = friend.get("/").contentAsString
        assertContains(shelf, Regex("""<img [^>]*src="/games/$azul/cover\?v=201">"""))
        assertContains(shelf, Regex("""<strong class="name">Azul"""))
        assertEquals(1, Regex("class=\"box printed\"").findAll(shelf).count())
        assertContains(friend.get("/games/$azul").contentAsString, "/games/$azul/cover?v=201")

        val picture = friend.get("/games/$azul/cover")
        assertEquals("image/jpeg" to "max-age=2592000, private", picture.contentType to picture.getHeader("Cache-Control"))
        assertEquals(480 to 320, ImageIO.read(picture.contentAsByteArray.inputStream()).let { it.width to it.height })
        assertEquals(listOf(404, 404), listOf(root, coup).map { friend.get("/games/$it/cover").status })

        games.setStatus(azul, Status.SOLD, withExpansions = false)
        assertEquals(404 to 200, friend.get("/games/$azul/cover").status to ownerBrowser().get("/games/$azul/cover").status)
    }

    @Test
    @Covers("game-lookup / Two expansions")
    fun `an expansion has its own cover`() {
        FakeBgg.game(208, "Pearlbrook", cover = FakeBgg.picture("pearlbrook.png"))
        val everdell = game("Everdell")
        val pearlbrook = games.add(GameDetails("Pearlbrook", bggId = 208), everdell).getOrElse { error("$it") }
        expansion(everdell, "Spirecrest")
        covers.fetchMissing()
        val friend = browserOf(friend())
        val address = Regex("src=\"([^\"]*/cover[^\"]*)\"").findAll(friend.get("/games/$everdell").contentAsString).single().groupValues[1]
        assertEquals("/games/$pearlbrook/cover?v=208", address)
        assertEquals(200, friend.get(address).status)
    }

    @Test
    @Covers("game-lookup / Another number")
    fun `another number brings another cover`() {
        FakeBgg.game(203, "Azul", cover = FakeBgg.picture("old.png"))
        FakeBgg.game(204, "Azul", cover = FakeBgg.picture("new.png"))
        val azul = game(GameDetails("Azul", bggId = 203))
        covers.fetchMissing()
        games.change(azul, games.find(azul)!!.details.copy(bggId = 204))
        assertFalse("cover?v" in friend.get("/").contentAsString)
        covers.fetchMissing()
        assertContains(friend.get("/").contentAsString, "/games/$azul/cover?v=204")
        assertEquals(setOf(204), covers.known())
    }

    @Test
    fun `asks only for what is missing, and not again on the same day`() {
        FakeBgg.game(205, "Azul", cover = "${FakeBgg.address}/pictures/gone.png")
        FakeBgg.game(206, "Root", cover = FakeBgg.picture("root.png"))
        FakeBgg.pictures["/pictures/text.png"] = "not a picture".toByteArray()
        FakeBgg.game(207, "Coup", cover = "${FakeBgg.address}/pictures/text.png")
        listOf("Azul" to 205, "Coup" to 207, "Root" to 206).forEach { (name, number) -> game(GameDetails(name, bggId = number)) }
        game(GameDetails("Sold", bggId = 208)).let { games.setStatus(it, Status.SOLD, withExpansions = false) }
        covers.fetchMissing()
        assertEquals(setOf(206), covers.known())
        assertEquals("/xmlapi2/thing?stats=1&id=205,207,206", FakeBgg.asked.first())

        FakeBgg.asked.clear()
        covers.fetchMissing()
        assertEquals(emptyList(), FakeBgg.asked)
        FakeBgg.picture("gone.png")
        clock.forward(Duration.ofHours(25))
        covers.fetchMissing()
        assertEquals(setOf(205, 206), covers.known())
    }

    @Test
    @Covers("game-lookup / Away for a month")
    fun `nothing on the shelf needs BoardGameGeek`() {
        FakeBgg.game(213, "Azul", cover = FakeBgg.picture("azul.png"))
        val azul = game(GameDetails("Azul", bggId = 213, players = 2..4))
        covers.fetchMissing()
        val before = friend.get("/games/$azul/cover").contentAsByteArray

        clock.forward(Duration.ofDays(31))
        FakeBgg.reset()
        FakeBgg.troubles += List(50) { 503 }
        val me = ownerBrowser()
        assertContains(browserOf(friend("Bram")).get("/").contentAsString, "/games/$azul/cover?v=213")
        assertContains(me.get("/games/$azul").contentAsString, "2–4")
        assertContentEquals(before, me.get("/games/$azul/cover").contentAsByteArray)
        me.post("/games", "name" to "Root", "bgg" to "214", "mechanic" to "${mechanic()}")
        assertContains(me.get("/").contentAsString, "Root")
        assertEquals(emptyList(), FakeBgg.asked)

        covers.fetchMissing()
        assertEquals(setOf(213), covers.known())
    }

    @Test
    fun `one strange game does not keep the others from their cover`() {
        FakeBgg.game(210, "Azul", cover = FakeBgg.picture("azul.png"))
        FakeBgg.game(211, "Broken <", cover = null)
        FakeBgg.game(212, "Root", cover = FakeBgg.picture("root.png"))
        listOf("Azul" to 210, "Broken" to 211, "Root" to 212).forEach { (name, number) -> game(GameDetails(name, bggId = number)) }
        repeat(4) { covers.fetchMissing() }
        assertEquals(setOf(210, 212), covers.known())
        FakeBgg.asked.clear()
        covers.fetchMissing()
        assertEquals(emptyList(), FakeBgg.asked)
    }

    @Test
    fun `leaves BoardGameGeek alone for an hour when it does not answer`() {
        FakeBgg.game(209, "Azul", cover = FakeBgg.picture("azul.png"))
        game(GameDetails("Azul", bggId = 209))
        FakeBgg.troubles += 404
        repeat(2) { covers.fetchMissing() }
        assertEquals(1, FakeBgg.asked.size)
        clock.forward(Duration.ofMinutes(61))
        covers.fetchMissing()
        assertEquals(setOf(209), covers.known())
    }

    @Test
    fun `waits an hour when the pictures are away, and skips the one that failed`() {
        listOf(215, 216, 217).forEach {
            FakeBgg.game(it, "Game $it", cover = FakeBgg.picture("$it.png"))
            game(GameDetails("Game $it", bggId = it))
        }
        FakeBgg.troubles += listOf(200, 200, 503)
        covers.fetchMissing()
        assertEquals(setOf(215), covers.known())
        covers.fetchMissing()
        assertEquals(setOf(215), covers.known())
        clock.forward(Duration.ofMinutes(61))
        covers.fetchMissing()
        assertEquals(setOf(215, 217), covers.known())
    }

    private companion object {
        var day = 2L
    }
}
