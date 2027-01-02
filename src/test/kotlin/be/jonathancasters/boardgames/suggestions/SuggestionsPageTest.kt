package be.jonathancasters.boardgames.suggestions

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Browser
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.loans.KnownBorrower
import be.jonathancasters.boardgames.loans.Loan
import be.jonathancasters.boardgames.loans.Loans
import be.jonathancasters.boardgames.plays.PlayDetails
import be.jonathancasters.boardgames.plays.Plays
import be.jonathancasters.boardgames.ratings.Opinion
import be.jonathancasters.boardgames.ratings.Ratings
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class SuggestionsPageTest : AppTest() {
    @Autowired
    lateinit var ratings: Ratings

    @Autowired
    lateinit var plays: Plays

    @Autowired
    lateinit var loans: Loans

    private lateinit var me: Browser

    @BeforeEach
    fun signIn() { me = ownerBrowser() }

    private fun chosenIn(page: String) = Regex("<input[^>]*name=\"players\"[^>]*>").findAll(page).filter { "checked" in it.value }
        .map { Regex("value=\"(\\d+)\"").find(it.value)!!.groupValues[1].toLong() }.toSet()

    @Test
    @Covers("game-suggestions / Reasons", "game-suggestions / We play this one", "game-collection / Remind the owner")
    fun `explains a suggestion and leads to its play`() {
        val (anna, bram) = friend("Anna") to friend("Bram")
        val everdell = game(GameDetails("Everdell", players = 1..1))
        val root = game(GameDetails("Root", players = 2..4, description = "Cats against birds"))
        listOf(everdell, root).forEach { filed(it, setOf("Animals"), setOf("Worker Placement")) }
        ratings.rate(everdell, anna, Opinion(9, null))
        ratings.rate(root, bram, Opinion(7, null))
        assertContains(me.get("/").contentAsString, "href=\"/suggestions\"")
        val page = me.get("/suggestions?players=${anna.id}&players=${bram.id}&guests=0&minutes=&complexity=").contentAsString
        listOf("My first choice", ">Cats against birds</p>", "New for Anna", "Looks like Everdell, which Anna loves", "± is a guess").forEach { assertContains(page, it) }
        assertEquals(setOf(anna.id, bram.id), chosenIn(page))

        val address = Regex("href=\"(/games/$root/plays/new[^\"]*)\"").find(page)!!.groupValues[1].replace("&amp;", "&")
        assertEquals(setOf(anna.id, bram.id), chosenIn(me.get(address).contentAsString))
    }

    @Test
    fun `shows what each person thinks, and when they last played`() {
        val people = listOf(friend("Anna Peeters"), friend("Anna Smet"), friend("Bram"))
        val azul = game(GameDetails("Azul", players = 2..4))
        ratings.rate(azul, people[0], Opinion(10, null))
        plays.add(azul, PlayDetails(LocalDate.of(2027, 1, 2), playerIds = setOf(people[0].id)))
        val page = me.get("/suggestions?guests=0&${people.joinToString("&") { "players=${it.id}" }}").contentAsString
        val opinions = Regex("<span>([^<]+)</span>\\s*<b( class=\"guess\")?>(?:.*?</span></span>)?.*?([\\d.]+)</b>", RegexOption.DOT_MATCHES_ALL).findAll(page.substringAfter("opinions-short")).map { it.groupValues }.toList()
        assertEquals(listOf("Anna Peeters" to "10", "Anna Smet" to "7.0", "Bram" to "7.0"), opinions.map { it[1] to it[3] })
        assertEquals(listOf(false, true, true), opinions.map { "guess" in it[2] })
        listOf("New for Anna Smet and Bram", "Last played on 2 January 2027").forEach { assertContains(page, it) }
    }

    @Test
    fun `looks ahead to a later day`() {
        val azul = game(GameDetails("Azul", players = 1..4))
        plays.add(azul, PlayDetails(LocalDate.of(2027, 1, 9)))
        assertContains(me.get("/suggestions?players=${owner.id}&guests=0&date=2027-01-09").contentAsString, "No game suits this table")
        val page = me.get("/suggestions?players=${owner.id}&guests=0&date=2027-06-04").contentAsString
        listOf("My first choice", "for Friday 4 June", "name=\"date\" value=\"2027-06-04\"").forEach { assertContains(page, it) }
    }

    @Test
    fun `says who has a lent game`() {
        val bram = friend("Bram")
        val azul = game(GameDetails("Azul", players = 1..4))
        loans.start(Loan(azul, KnownBorrower(bram), LocalDate.of(2027, 1, 3)))
        assertContains(me.get("/suggestions?players=${owner.id}&guests=0").contentAsString, "Bram has it")
        assertContains(me.get("/suggestions?players=${bram.id}&guests=0").contentAsString, "Ask Bram to bring it")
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
        assertContains(none, "suits 2 players")

        games.change(game("Coup"), GameDetails("Coup", players = 1..2))
        val coup = games.all().single { it.name == "Coup" }.id
        plays.add(coup, PlayDetails(LocalDate.of(2027, 1, 9)))
        assertContains(me.get("/suggestions?players=${owner.id}&guests=0").contentAsString, "The first one to play again is Coup, from 9 March")
    }

    @Test
    fun `keeps what was asked, and shows each game in its section`() {
        val anna = friend("Anna")
        fun add(name: String, minutes: IntRange, complexity: String, score: Int? = null) =
            game(GameDetails(name, players = 1..4, playtime = minutes, complexity = complexity.toBigDecimal())).also { id -> score?.let { ratings.rate(id, anna, Opinion(it, null)) } }
        add("Azul", 30..45, "1.8", 10)
        add("Splendor", 30..30, "1.8", 9)
        add("Cascadia", 30..45, "1.8")
        add("Root", 60..90, "3.8", 10)
        add("Hive", 20..20, "3.5", 10)
        add("Risk", 60..60, "2", 2)
        val page = me.get("/suggestions?players=${anna.id}&guests=&minutes=60&complexity=NORMAL").contentAsString
        fun section(from: String, to: String) = page.substringAfter(">$from<").substringBefore(">$to<")
        assertContains(section("My first choice", "Also good"), "Azul")
        assertContains(section("My first choice", "Also good"), "30–45 min")
        assertContains(section("Also good", "Something new"), "Splendor")
        assertContains(section("Something new", "Not for everyone"), "Cascadia")
        assertContains(page.substringAfter(">Not for everyone<"), "Risk")
        assertFalse("Root" in page || "Hive" in page)
        assertEquals(setOf(anna.id), chosenIn(page))
        listOf("60", "NORMAL").forEach { assertContains(page, Regex("<option[^>]*(value=\"$it\"[^>]*selected|selected[^>]*value=\"$it\")")) }
        assertContains(page, "value=\"0\"")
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
