package be.jonathancasters.boardgames.plays

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Browser
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.Status
import be.jonathancasters.boardgames.ratings.Opinion
import be.jonathancasters.boardgames.ratings.Ratings
import be.jonathancasters.boardgames.wishes.Stage
import be.jonathancasters.boardgames.wishes.Wishes
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import java.time.Duration
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

/** The test clock starts on 10 January 2027 at 20:00 in Brussels. */
class JournalTest : AppTest() {
    @Autowired
    lateinit var plays: Plays

    @Autowired
    lateinit var others: OtherGames

    @Autowired
    lateinit var ratings: Ratings

    @Autowired
    lateinit var wishes: Wishes

    private lateinit var me: Browser

    @BeforeEach
    fun signIn() { me = ownerBrowser() }

    private fun log(game: String, vararg fields: Pair<String, String>, date: String = "2027-01-10"): String =
        me.post("/plays/new", "game" to game, "date" to date, *fields).redirectedUrl!!

    private fun journal(query: String = "") = me.get("/journal$query").contentAsString

    /** Each game in the journal, as its name and how often it was played. */
    private fun played(query: String = "") = Regex("<h2>(?:<a[^>]*>)?([^<]*)(?:</a>)?</h2>\\s*<b class=\"times\">(\\d+)×")
        .findAll(journal(query)).map { it.groupValues[1] to it.groupValues[2].toInt() }.toList()

    @Test
    @Covers("play-journal / Game night at a friend's", "play-journal / Friend looks around")
    fun `a game of someone else is in the journal, and nowhere else`() {
        game("Azul")
        val bram = friend("Bram")
        log("Heat", "place" to "Bram's", "players" to "${bram.id}")
        assertEquals(listOf("Heat" to 1), played())
        listOf("Not mine", "Where: Bram&#39;s", "last on 10 January").forEach { assertContains(journal(), it) }
        val play = plays.all().single()
        assertEquals(PlayDetails(LocalDate.of(2027, 1, 10), 1, emptySet(), setOf(owner.id, bram.id), "Bram's"), play.details)

        val phone = browserOf(bram)
        listOf("/", "/?q=heat", "/statistics", "/mechanics").forEach { assertFalse("Heat" in phone.get(it).contentAsString.replace("value=\"heat\"", ""), it) }
        assertEquals(404, phone.get("/games/${play.gameId}").status)
        assertContains(me.get("/").contentAsString, "1 game<")
        assertContains(me.get("/statistics").contentAsString, Regex("<dd>0</dd>\\s*<dt>times played"))
        assertFalse("Heat" in me.get("/qr-codes").contentAsString)
    }

    @Test
    @Covers("play-journal / Played there again")
    fun `the same name or number is the same game`() {
        log("https://boardgamegeek.com/boardgame/366013/heat-pedal-to-the-metal")
        assertContains(me.get("/plays/new").contentAsString, "<option value=\"Heat pedal to the metal\">")
        log("HEAT pedal to the métal", "times" to "2", "place" to "At home")
        log("https://boardgamegeek.com/boardgame/366013")
        assertEquals(listOf("Heat pedal to the metal" to 3), played())
    }

    @Test
    fun `quick taps make one game and one play`() {
        val taps = (1..8).toList().parallelStream().map { others.findOrAdd("Heat", null).id }.toList()
        assertEquals(1, taps.toSet().size)
        repeat(2) { log("Heat") }
        assertEquals(listOf("Heat" to 1), played())
    }

    @Test
    @Covers("play-journal / Game is on the shelf", "play-journal / Quick log")
    fun `typing the name of an own game logs a play for it`() {
        val azul = game("Azul")
        val address = log("azul", "players" to "${owner.id}")
        val play = plays.of(azul).single()
        assertEquals("/games/$azul?logged=${play.id}#plays", address)
        assertEquals(setOf(owner.id), play.details.playerIds)
        assertContains(me.get("/games/$azul?logged=${play.id}").contentAsString, "Undo")
        assertContains(me.get("/plays/new").contentAsString, Regex("name=\"players\"[^>]*value=\"${owner.id}\"[^>]*checked|checked[^>]*name=\"players\"[^>]*value=\"${owner.id}\"|value=\"${owner.id}\"[^>]*checked"))

        games.setStatus(azul, Status.SOLD, false)
        log("Azul", date = "2027-01-09")
        assertEquals(2, plays.of(azul).size)
        assertContains(journal(), ">Sold<")
        assertEquals(emptyList(), others.all())
    }

    @Test
    @Covers("play-journal / This year", "play-journal / Without the owner", "play-journal / Nobody chosen", "play-journal / Another year")
    fun `shows a year of what the owner played`() {
        val (azul, root) = game("Azul") to game("Root")
        val bram = friend("Bram")
        plays.add(azul, PlayDetails(LocalDate.of(2027, 1, 4), 2, playerIds = setOf(owner.id, bram.id)))
        plays.add(azul, PlayDetails(LocalDate.of(2027, 1, 6)))
        plays.add(root, PlayDetails(LocalDate.of(2027, 1, 6), 5, playerIds = setOf(bram.id)))
        log("Heat")
        assertEquals(listOf("Azul" to 3, "Heat" to 1), played())
        val page = journal()
        assertContains(page, "What I played in 2027")
        assertEquals(listOf("2", "4", "1"), Regex("<dd>(\\d+)</dd>").findAll(page).map { it.groupValues[1] }.toList())
        assertFalse("class=\"years\"" in page)

        clock.forward(Duration.ofDays(365))
        signIn()
        assertEquals(emptyList(), played())
        assertContains(journal(), "href=\"/journal?year=2027\"")
        assertEquals(listOf("Azul" to 3, "Heat" to 1), played("?year=2027"))
    }

    @Test
    @Covers("play-journal / Worth buying", "play-journal / Bought it")
    fun `a game that is bought brings its plays and score to the shelf`() {
        val bram = browserOf(friend("Bram"))
        log("Heat", "place" to "Bram's")
        log("Heat", date = "2027-01-09")
        val heat = others.all().single().id
        assertEquals("/journal?year=2027#game-$heat", me.post("/journal/$heat/score", "score" to "8", "year" to "2027").redirectedUrl)
        assertContains(journal(), Regex("My score:</span>\\s*<b>8</b>"))
        assertEquals(404, bram.get("/games/$heat").status)

        val form = me.get("/games/new?playedElsewhere=$heat").contentAsString
        assertContains(form, "value=\"Heat\"")
        assertEquals("/games/$heat", me.post("/games", "name" to "Heat: Pedal to the Metal", "mechanic" to "${mechanic()}", "playedElsewhere" to "$heat").redirectedUrl)
        assertEquals(emptyList(), others.all())
        val page = bram.get("/games/$heat").contentAsString
        listOf("Heat: Pedal to the Metal", "2 times", "<dd>8</dd>").forEach { assertContains(page, it) }
        assertFalse("Bram&#39;s" in page)
        assertContains(me.get("/games/$heat").contentAsString, "Where: Bram&#39;s")
    }

    @Test
    @Covers("play-journal / Bought it in another way", "play-journal / Wants it too")
    fun `the want list and the shelf recognise a game from the journal`() {
        log("Heat")
        val heat = others.all().single().id
        assertContains(journal(), ">On the want list<")
        me.post("/wishes", "name" to "Heat", "bgg" to "", "stage" to "TO_LOOK_INTO")
        assertEquals(Stage.TO_LOOK_INTO, wishes.all().single().details.stage)
        assertContains(journal(), ">On your want list<")
        assertEquals(listOf("Heat" to 1), played())

        me.post("/games", "name" to "heat", "mechanic" to "${mechanic()}", "wish" to "${wishes.all().single().id}")
        assertEquals(heat, games.all().single().id)
        assertEquals(1, plays.of(heat).size)

        log("https://boardgamegeek.com/boardgame/230802/azul")
        val azul = game(GameDetails("Azul, second edition", bggId = 230802))
        assertEquals(1, plays.of(azul).size)
    }

    @Test
    fun `a number on the shelf wins from a game of someone else`() {
        log("https://boardgamegeek.com/boardgame/7/heat")
        val (azul, everdell) = game("Azul") to game("Everdell")
        games.change(azul, GameDetails("Azul", mechanic(), bggId = 7))
        assertNull(others.all().single().bggId)
        log("https://boardgamegeek.com/boardgame/8/root")
        games.add(GameDetails("Pearlbrook", bggId = 8), everdell)
        assertEquals(listOf(null, null), others.all().map { it.bggId })
    }

    @Test
    @Covers("play-journal / Wrong evening")
    fun `a game leaves with its last play, also when it has a score`() {
        log("Heat")
        log("Root")
        val heat = others.all().single { it.name == "Heat" }.id
        ratings.rate(heat, owner, Opinion(8, null))
        val play = plays.of(heat).single()
        assertContains(me.get("/plays/${play.id}").contentAsString, "Back to Heat")
        assertEquals("/journal", me.post("/plays/${play.id}", "date" to "2027-01-08", "times" to "3").redirectedUrl)
        assertEquals(listOf("Heat" to 3, "Root" to 1), played())

        assertEquals("/journal", me.post("/plays/${play.id}/delete").redirectedUrl)
        assertEquals(listOf("Root" to 1), played())
        assertEquals(listOf("Root"), others.all().map { it.name })
        assertEquals(404, me.post("/journal/$heat/score", "score" to "8", "year" to "2027").status)
    }

    @Test
    fun `asks for what is missing and keeps the rest`() {
        fun problem(vararg fields: Pair<String, String>) = me.post("/plays/new", "date" to "2027-01-10", *fields).also { assertEquals(422, it.status) }.contentAsString
        assertContains(problem("game" to " ", "place" to "Home"), "Fill in which game you played")
        assertContains(problem("game" to " ", "place" to "Home"), "value=\"Home\"")
        assertContains(problem("game" to "a".repeat(151)), "at most 150 characters")
        assertContains(problem("game" to "Heat", "place" to "a".repeat(51)), "at most 50 characters")
        assertEquals(emptyList(), others.all())
    }
}

class ShortcutsTest : AppTest() {
    @Test
    @Covers("shortcuts / At the table", "shortcuts / Friend")
    fun `the plus button is on every page of the owner, and on none of a friend`() {
        val azul = game()
        val (me, anna) = ownerBrowser() to browserOf(friend("Anna"))
        fun choices(page: String) = Regex("<a[^>]* href=\"([^\"]+)\"").findAll(page.substringAfter("id=\"add\"", "").substringBefore("</nav>")).map { it.groupValues[1] }.toList()
        listOf("/", "/games/$azul", "/statistics", "/tour").forEach {
            assertEquals(listOf("/plays/new", "/wishes/new", "/games/new"), choices(me.get(it).contentAsString), it)
            val page = anna.get(it).contentAsString
            assertEquals(emptyList(), choices(page), it)
            assertFalse("wish-dialog" in page, it)
        }
        assertFalse("wish-dialog" in browser().get("/invite").contentAsString)
    }
}
