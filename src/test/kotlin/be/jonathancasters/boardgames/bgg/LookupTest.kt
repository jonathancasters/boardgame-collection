package be.jonathancasters.boardgames.bgg

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.FakeBgg
import be.jonathancasters.boardgames.games.GameDetails
import org.junit.jupiter.api.BeforeEach
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class LookupTest : AppTest() {
    @BeforeEach
    fun someGames() {
        FakeBgg.reset()
        FakeBgg.game(101, "Azul", raters = 90000)
        FakeBgg.game(102, "Azul Duel", raters = 5000)
        FakeBgg.game(103, "Azul: Crystal Mosaic", raters = 3000, isExpansion = true)
    }

    private val me by lazy { ownerBrowser() }

    /** The name of each result, with its number or the address of the game on the shelf. */
    private fun resultsIn(page: String) = Regex("""<(?:a href|button class="plain"[^>]* value)="([^"]*)"[^>]*>\s*<strong>([^<]*)""").findAll(page).map { it.groupValues[2] to it.groupValues[1] }.toList()

    private fun fieldIn(page: String, name: String) = Regex("""<input[^>]*name="$name"[^>]*>""").find(page.substringAfter("novalidate"))?.value.orEmpty().substringAfter(" value=\"", "").substringBefore('"')

    @Test
    @Covers("game-lookup / Well-known game", "game-lookup / New game", "game-lookup / Nothing found", "game-lookup / BoardGameGeek does not answer")
    fun `finds a game and fills in the form`() {
        val found = me.get("/games/new?search=azul").contentAsString
        assertEquals(listOf("Azul" to "101", "Azul Duel" to "102"), resultsIn(found))
        assertContains(found, "2017 · 2–4 players")

        val filled = me.post("/games", "fill" to "101").contentAsString
        assertEquals(listOf("Azul", "2", "4", "30", "45", "1.77", "101"), listOf("name", "minPlayers", "maxPlayers", "minPlaytime", "maxPlaytime", "complexity", "bgg").map { fieldIn(filled, it) })
        assertContains(filled, "On BoardGameGeek: Open Drafting, Pattern Building")
        assertContains(filled, "Choose a main mechanic")
        assertEquals(emptyList(), games.all())

        assertContains(me.get("/games/new?search=zzz").contentAsString, "doesn’t know a game with that name")
        FakeBgg.troubles += 404
        val away = me.get("/games/new?search=busy").contentAsString
        assertContains(away, "doesn’t answer now")
        assertContains(away, "name=\"mechanic\"")
    }

    @Test
    @Covers("game-lookup / Address instead of a name", "game-lookup / Expansion", "game-lookup / Already on the shelf")
    fun `looks for what fits the page`() {
        FakeBgg.game(366013, "Heat")
        assertEquals(listOf("Heat"), resultsIn(me.get("/games/new?search=https://boardgamegeek.com/boardgame/366013/heat-pedal").contentAsString).map { it.first })

        val azul = game(GameDetails("Azul", bggId = 101))
        assertEquals(listOf("Azul: Crystal Mosaic" to "103"), resultsIn(me.get("/games/$azul/expansions/new?search=azul").contentAsString))
        assertEquals("Azul: Crystal Mosaic", fieldIn(me.post("/games/$azul/expansions", "fill" to "103").contentAsString, "name"))

        val again = me.get("/games/new?search=azul").contentAsString
        assertEquals("/games/$azul", resultsIn(again).first().second)
        assertContains(again, "On your shelf")
        assertEquals("Azul" to "101", resultsIn(me.get("/games/$azul/edit?search=azul").contentAsString).first())
    }

    @Test
    @Covers("game-lookup / Typed first, looked up later")
    fun `keeps what was typed but not saved yet`() {
        val page = me.post("/games", "fill" to "101", "name" to "", "description" to "With the blue tiles", "minPlaytime" to "60", "mechanic" to "${mechanic("Dice and luck")}", "tags" to "${tag("Family")}", "wish" to "7").contentAsString
        assertEquals(listOf("Azul", "60", "", "2", "7"), listOf("name", "minPlaytime", "maxPlaytime", "minPlayers", "wish").map { fieldIn(page, it) })
        listOf("With the blue tiles</textarea>", "<option[^>]* selected=[^>]*>Dice", "<input[^>]*name=\"tags\"[^>]* checked=[^>]*><span>Family").forEach { assertContains(page, Regex(it)) }

        FakeBgg.troubles += 404
        val away = me.post("/games", "fill" to "199", "description" to "With the blue tiles").contentAsString
        assertContains(away, "doesn’t answer now")
        assertContains(away, "With the blue tiles</textarea>")
    }

    @Test
    @Covers("game-lookup / Wrong one first")
    fun `a second choice replaces what the first one filled in`() {
        FakeBgg.game(104, "Azul Mini", players = 1 to 2, playtime = 20 to 20, weight = "2.1")
        fun choose(number: Int, page: String, vararg typed: Pair<String, String>): String {
            val fields = listOf("name", "minPlayers", "maxPlayers", "minPlaytime", "maxPlaytime", "complexity", "bgg", "filledFrom")
            return me.post("/games", "fill" to "$number", *(fields.associateWith { fieldIn(page, it) } + typed).toList().toTypedArray()).contentAsString
        }
        fun valuesIn(page: String) = listOf("name", "minPlayers", "maxPlayers", "minPlaytime", "maxPlaytime", "complexity", "bgg").map { fieldIn(page, it) }

        val wrong = me.post("/games", "fill" to "104").contentAsString
        assertEquals(listOf("Azul Mini", "1", "2", "20", "", "2.1", "104"), valuesIn(wrong))
        assertEquals(listOf("Azul", "2", "4", "30", "45", "1.77", "101"), valuesIn(choose(101, wrong)))
        assertEquals(listOf("My Azul", "1", "3", "20", "25", "3", "101"), valuesIn(choose(101, wrong, "name" to "My Azul", "maxPlayers" to "3", "maxPlaytime" to "25", "complexity" to "3")))
    }

    @Test
    @Covers("game-lookup / Own values stay")
    fun `fills in only what is empty`() {
        val azul = game(GameDetails("Azul (mini)", playtime = 60..60))
        val page = me.post("/games/$azul/edit", "fill" to "101", "name" to "Azul (mini)", "minPlaytime" to "60", "mechanic" to "${mechanic()}").contentAsString
        assertEquals(listOf("Azul (mini)", "60", "", "2", "4", "1.77", "101"), listOf("name", "minPlaytime", "maxPlaytime", "minPlayers", "maxPlayers", "complexity", "bgg").map { fieldIn(page, it) })
        assertContains(page, "Filled in. Check it, and save.")
        assertEquals(GameDetails("Azul (mini)", mechanic(), playtime = 60..60), games.find(azul)!!.details)
    }

    @Test
    @Covers("game-lookup / Friend looks at the bottom of a page")
    fun `credits BoardGameGeek on every page`() {
        listOf(browserOf(friend()).get("/"), browser().get("/invite"), me.get("/people")).forEach { page ->
            assertContains(page.contentAsString, Regex("""<a [^>]*href="https://boardgamegeek.com"[^>]*><img alt="Powered by BGG""""))
        }
        assertFalse("lookup" in browserOf(friend("Bram")).get("/").contentAsString)
    }
}
