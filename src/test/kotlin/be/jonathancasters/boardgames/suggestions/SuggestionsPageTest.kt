package be.jonathancasters.boardgames.suggestions

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Browser
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.ratings.Opinion
import be.jonathancasters.boardgames.ratings.Ratings
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class SuggestionsPageTest : AppTest() {
    @Autowired
    lateinit var ratings: Ratings

    private lateinit var me: Browser

    @BeforeEach
    fun signIn() { me = ownerBrowser() }

    private fun chosenIn(page: String) = Regex("<input[^>]*name=\"players\"[^>]*>").findAll(page).filter { "checked" in it.value }
        .map { Regex("value=\"(\\d+)\"").find(it.value)!!.groupValues[1].toLong() }.toSet()

    @Test
    @Covers("game-suggestions / Reasons", "game-suggestions / We play this one")
    fun `explains a suggestion and leads to its play`() {
        val (anna, bram) = friend("Anna") to friend("Bram")
        val everdell = game(GameDetails("Everdell", players = 1..1))
        val root = game(GameDetails("Root", players = 2..4))
        ratings.rate(everdell, anna, Opinion(9, null))
        ratings.rate(root, bram, Opinion(7, null))
        assertContains(me.get("/").contentAsString, "href=\"/suggestions\"")
        val page = me.get("/suggestions?players=${anna.id}&players=${bram.id}&guests=0&minutes=&complexity=").contentAsString
        listOf("My first choice", "New for Anna", "Looks like Everdell, which Anna loves", "± is a guess").forEach { assertContains(page, it) }
        assertEquals(setOf(anna.id, bram.id), chosenIn(page))

        val address = Regex("href=\"(/games/$root/plays/new[^\"]*)\"").find(page)!!.groupValues[1].replace("&amp;", "&")
        assertEquals(setOf(anna.id, bram.id), chosenIn(me.get(address).contentAsString))
    }

    @Test
    fun `an expansion that is needed is already chosen in the play`() {
        val everdell = game(GameDetails("Everdell", players = 1..4))
        val newleaf = games.add(GameDetails("Newleaf", players = 1..6), everdell).getOrNull()!!
        val page = me.get("/suggestions?players=${owner.id}&guests=4").contentAsString
        assertContains(page, "Together with Newleaf")
        assertContains(page, "expansions=$newleaf")
        assertContains(me.get("/games/$everdell/plays/new?players=${owner.id}&expansions=$newleaf").contentAsString, Regex("name=\"expansions\"[^>]*checked|checked[^>]*name=\"expansions\"|value=\"$newleaf\"[^>]*checked"))
    }

    @Test
    @Covers("game-suggestions / Nobody chosen", "game-suggestions / Nothing suits")
    fun `asks who plays, and says when nothing suits`() {
        game("Azul")
        val first = me.get("/suggestions").contentAsString
        assertEquals(setOf(owner.id), chosenIn(first))
        assertFalse("role=\"alert\"" in first || "My first choice" in first)
        assertContains(me.get("/suggestions?guests=3").contentAsString, "Choose who plays along")
        val none = me.get("/suggestions?players=${owner.id}&guests=1").contentAsString
        assertContains(none, "No game suits this table")
        assertContains(none, "I don’t know enough about these")
    }

    @Test
    @Covers("game-suggestions / Friend asks for suggestions")
    fun `is only for the owner`() {
        game("Azul")
        val anna = browserOf(friend("Anna"))
        assertEquals(403, anna.get("/suggestions").status)
        assertFalse("/suggestions" in anna.get("/").contentAsString)
    }
}
