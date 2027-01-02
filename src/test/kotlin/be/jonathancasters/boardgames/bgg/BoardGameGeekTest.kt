package be.jonathancasters.boardgames.bgg

import arrow.core.left
import arrow.core.right
import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.DeepLSettings
import be.jonathancasters.boardgames.FakeBgg
import be.jonathancasters.boardgames.OwnerSettings
import be.jonathancasters.boardgames.PushSettings
import be.jonathancasters.boardgames.TestClock
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Assertions.assertTimeoutPreemptively
import java.time.Duration
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardGameGeekTest {
    private val clock = TestClock()
    private val bgg = with(token = " secret\n\n")

    private fun with(token: String) =
        BoardGameGeek(AppSettings("", false, "", LocalDate.EPOCH, "", FakeBgg.address, "${FakeBgg.address}/pictures", token, Duration.ZERO, Duration.ofMillis(500), DeepLSettings("", emptyList(), Duration.ZERO), PushSettings(emptyList(), Duration.ZERO, Duration.ZERO), OwnerSettings("", "", "")), clock)

    @BeforeEach
    fun reset() = FakeBgg.reset()

    private fun search(typed: String) = bgg.search(typed, expansions = false).getOrNull()?.map { it.name }

    @Test
    fun `reads what is known, and leaves out what is not`() {
        FakeBgg.game(1, "Azul", mechanics = listOf("Open Drafting"), categories = listOf("Puzzle"), cover = "https://x/azul.jpg", raters = 7)
        assertEquals(BggGame(1, "Azul", false, 2017, 2..4, 30..45, "1.77".toBigDecimal(), listOf(BggTerm(TermKind.CATEGORY, 1009, "Puzzle"), BggTerm(TermKind.MECHANISM, 2041, "Open Drafting")), "https://x/azul.jpg", 7, "7.70".toBigDecimal()), bgg.find(1).getOrNull())

        FakeBgg.game(2, "Prototype", year = 0, players = 0 to 0, playtime = 0 to 0, weight = "0", raters = 0, mechanics = emptyList(), categories = emptyList(), score = "0")
        assertEquals(BggGame(2, "Prototype", false, null, null, null, null, emptyList(), null, 0, null), bgg.find(2).getOrNull())
        assertNull(bgg.find(3).getOrNull())
    }

    @Test
    fun `reads with how many players people like it`() {
        FakeBgg.game(1, "Azul", poll = mapOf("1" to listOf(0, 1, 3), "2" to listOf(60, 30, 5), "3" to listOf(30, 30, 0), "4" to listOf(20, 30, 50), "5" to listOf(1, 30, 32), "6" to listOf(20, 10, 25), "7" to listOf(3, 2, 0), "4+" to listOf(0, 0, 90)))
        assertEquals(PlayersPoll(best = setOf(2, 7), worst = setOf(5)), bgg.find(1).getOrNull()?.poll)
    }

    @Test
    fun `makes sense of half a range`() {
        fun ranges(id: Int, players: Pair<Int, Int>, playtime: Pair<Int, Int>): Pair<IntRange?, IntRange?> {
            FakeBgg.game(id, "Game", players = players, playtime = playtime)
            return bgg.find(id).getOrNull()!!.let { it.players to it.playtime }
        }
        assertEquals(2..2 to 45..45, ranges(1, 2 to 0, 0 to 45))
        assertEquals(3..3 to 60..60, ranges(2, 3 to 2, 60 to 30))
        assertEquals(2..2 to null, ranges(3, 2 to 999, 60000 to 90000))
        assertEquals(1..99 to 1..6000, ranges(4, 1 to 99, 1 to 6000))
        listOf("1" to "1.00", "5" to "5.00", "0.9" to null, "5.1" to null).forEachIndexed { index, (weight, complexity) ->
            FakeBgg.game(10 + index, "Game", weight = weight)
            assertEquals(complexity, bgg.find(10 + index).getOrNull()!!.complexity?.toString())
        }
    }

    @Test
    fun `asks for the closest names, and puts the best known first`() {
        (1..30).forEach { FakeBgg.game(it, "Azul, edition number $it", raters = it) }
        FakeBgg.game(50, "Azul", raters = 90)
        FakeBgg.game(51, "Queen of Azul", raters = 99)
        FakeBgg.game(52, "Azul Mini", raters = 99, isExpansion = true)
        FakeBgg.game(53, "Azul Duel", raters = 95)

        val found = search("  azul ")!!
        assertEquals(listOf("Azul Duel", "Azul"), found.take(2))
        assertEquals(10, found.size)
        assertEquals(20, FakeBgg.asked.last().substringAfter("id=").split(",").size)
    }

    @Test
    fun `asks only once a day, and only with the token`() {
        FakeBgg.game(1, "Azul")
        repeat(2) { assertEquals(listOf("Azul"), search("Azul")) }
        assertEquals(listOf("Azul"), search("AZÚL"))
        assertEquals(listOf("/xmlapi2/search?type=boardgame&query=Azul", "/xmlapi2/thing?stats=1&id=1"), FakeBgg.asked)
        assertEquals(setOf<String?>("Bearer secret"), FakeBgg.tokens.toSet())

        clock.forward(Duration.ofHours(25))
        search("Azul")
        assertEquals(4, FakeBgg.asked.size)
        assertEquals(emptyList(), search("  "))
        assertEquals(4, FakeBgg.asked.size)
    }

    @Test
    fun `tries again when it is busy, and gives up in the end`() {
        FakeBgg.game(1, "Azul")
        FakeBgg.troubles += listOf(202, 503)
        assertEquals("Azul", bgg.find(1).getOrNull()?.name)
        assertEquals(3, FakeBgg.asked.size)

        fun problem(id: Int, vararg statuses: Int): BggProblem? = FakeBgg.run { asked.clear(); troubles.clear(); troubles += statuses.toList() }.let { bgg.find(id).leftOrNull() }
        assertEquals(BggProblem.NO_ANSWER to 3, problem(2, 429, 500, 502, 200) to FakeBgg.asked.size)
        assertEquals(BggProblem.NO_ANSWER to 1, problem(2, 302) to FakeBgg.asked.size)
        assertEquals(BggProblem.TOKEN_REFUSED to 1, problem(2, 401) to FakeBgg.asked.size)
    }

    @Test
    fun `survives an answer that makes no sense`() {
        listOf("<html>Be right back", "", "<?xml version=\"1.0\" encoding=\"strange\"?><items>", "<!DOCTYPE x [<!ENTITY a SYSTEM \"file:///etc/hostname\">]><items><item id=\"1\" type=\"boardgame\"><name type=\"primary\" value=\"A\"/>&a;</item></items>").forEach {
            FakeBgg.nonsense = it
            assertEquals(BggProblem.UNREADABLE, bgg.find(1).leftOrNull(), it)
        }
    }

    @Test
    fun `reads names with characters that are not allowed`() {
        FakeBgg.game(1, "Az&#11;ul &#x1F;&amp; &#39;friends&#39;")
        assertEquals("Azul & 'friends'", bgg.find(1).getOrNull()?.name)
    }

    @Test
    fun `does not wait forever for the rest of an answer`() {
        FakeBgg.stalls = true
        assertTimeoutPreemptively(Duration.ofSeconds(2)) { assertEquals(BggProblem.NO_ANSWER, bgg.find(1).leftOrNull()) }
    }

    @Test
    fun `is only on with a token that can be sent`() =
        assertEquals(listOf(true, false, false, false), listOf("1234-abcd", "", " \n", "12 34\n56").map { with(it).isOn })

    @Test
    fun `fetches pictures from one place, without the token`() {
        val address = FakeBgg.picture("azul.png")
        assertTrue(bgg.picture(address).getOrNull()!!.isNotEmpty())
        assertEquals(listOf<String?>(null), FakeBgg.tokens)
        listOf("${FakeBgg.address}/pictures/gone.png", "${FakeBgg.address}/xmlapi2/thing?id=1", "${FakeBgg.address}/picturesque/a.png").forEach { assertEquals(null.right(), bgg.picture(it), it) }
        assertEquals(2, FakeBgg.asked.size)
        listOf(429, 500, 503).forEach {
            FakeBgg.troubles += it
            assertEquals(BggProblem.NO_ANSWER.left(), bgg.picture(address), "$it")
        }
    }
}
