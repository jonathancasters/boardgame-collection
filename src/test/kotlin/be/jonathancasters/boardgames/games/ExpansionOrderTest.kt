package be.jonathancasters.boardgames.games

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.plays.PlayDetails
import be.jonathancasters.boardgames.plays.Plays
import org.springframework.beans.factory.annotation.Autowired
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ExpansionOrderTest : AppTest() {
    @Autowired
    lateinit var plays: Plays

    private val carcassonne by lazy { game("Carcassonne") }
    private val inns by lazy { expansion(carcassonne, "Inns") }
    private val abbey by lazy { expansion(carcassonne, "abbey") }
    private val traders by lazy { expansion(carcassonne, "Traders") }
    private val anna by lazy { browserOf(friend("Anna")) }

    private fun played(expansion: Long, times: Int) =
        plays.add(carcassonne, PlayDetails(LocalDate.of(2027, 1, 2), times = times, expansionIds = setOf(expansion)))

    private fun orderOf(page: String) = Regex("<li id=\"expansion-\\d+\">\\s*<strong>([^<]+)").findAll(page).map { it.groupValues[1] }.toList()

    private fun chosenIn(page: String) = Regex("<a aria-current=\"true\"[^>]*id=\"by-(\\w+)\"").findAll(page).map { it.groupValues[1] }.toList()

    private fun open(address: String) = anna.get(address).contentAsString

    @Test
    @Covers("game-collection / Most played expansions", "game-collection / Rating of the owner")
    fun `expansions stand by name, by times played or by the rating of the owner`() {
        listOf(inns to 3, abbey to 1).forEach { (expansion, times) -> played(expansion, times) }
        val me = ownerBrowser()
        me.post("/games/$traders/rating", "score" to "9")
        me.post("/games/$abbey/rating", "score" to "7")
        anna.post("/games/$inns/rating", "score" to "10")

        mapOf(
            "" to ("NAME" to listOf("abbey", "Inns", "Traders")),
            "?sort=PLAYS" to ("PLAYS" to listOf("Inns", "abbey", "Traders")),
            "?sort=OWNER" to ("OWNER" to listOf("Traders", "abbey", "Inns")),
            // An order of the shelf
            "?sort=FRIENDS" to ("NAME" to listOf("abbey", "Inns", "Traders")),
        ).forEach { (query, expected) ->
            val page = open("/games/$carcassonne$query")
            assertEquals(expected.second, orderOf(page), query)
            assertEquals(listOf(expected.first), chosenIn(page), query)
        }
    }

    @Test
    @Covers("game-collection / Rate in between")
    fun `the order stays while rating an expansion`() {
        played(traders, 1)
        played(inns, 2)
        val inOrder = listOf("Inns", "Traders")
        assertEquals(2, Regex("<input [^>]*name=\"sort\"[^>]*value=\"PLAYS\"|<input [^>]*value=\"PLAYS\"[^>]*name=\"sort\"").findAll(open("/games/$carcassonne?sort=PLAYS")).count())

        assertEquals(inOrder, orderOf(anna.post("/games/$traders/rating", "score" to "", "sort" to "PLAYS").contentAsString))
        val saved = anna.post("/games/$traders/rating", "score" to "8", "sort" to "PLAYS").redirectedUrl!!
        assertEquals("/games/$carcassonne?saved=$traders&sort=PLAYS#expansion-$traders", saved)
        assertEquals(inOrder, orderOf(open(saved.substringBefore("#"))))
        assertEquals("/games/$carcassonne?sort=PLAYS#expansion-$traders", anna.post("/games/$traders/rating/remove", "sort" to "PLAYS").redirectedUrl)
    }

    @Test
    @Covers("game-collection / One expansion")
    fun `one expansion needs no order`() {
        inns
        assertFalse("class=\"orders\"" in open("/games/$carcassonne"))
        abbey
        assertContains(open("/games/$carcassonne"), "class=\"orders\"")
        // Friends do not see what was sold, so they have nothing to choose either
        games.setStatus(abbey, Status.SOLD, withExpansions = false)
        assertFalse("class=\"orders\"" in open("/games/$carcassonne"))
    }

    @Test
    fun `equal expansions stand by name`() {
        listOf(traders, inns, abbey).forEach { played(it, 2) }
        assertEquals(listOf("abbey", "Inns", "Traders"), orderOf(open("/games/$carcassonne?sort=PLAYS")))
    }

    @Test
    fun `rating the game itself leads back to its page`() {
        assertEquals("/games/$carcassonne?saved=$carcassonne", anna.post("/games/$carcassonne/rating", "score" to "8").redirectedUrl)
        assertEquals("/games/$carcassonne", anna.post("/games/$carcassonne/rating/remove").redirectedUrl)
    }
}
