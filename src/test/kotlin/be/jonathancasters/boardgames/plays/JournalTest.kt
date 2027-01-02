package be.jonathancasters.boardgames.plays

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Browser
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.OtherGames
import be.jonathancasters.boardgames.games.Status
import be.jonathancasters.boardgames.ratings.Opinion
import be.jonathancasters.boardgames.ratings.Ratings
import be.jonathancasters.boardgames.wishes.Stage
import be.jonathancasters.boardgames.wishes.Wishes
import java.time.Duration
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired

/** The test clock starts on 10 January 2027 at 20:00 in Brussels. */
class JournalTest : AppTest() {
    @Autowired
    lateinit var plays: Plays

    @Autowired
    lateinit var others: OtherGames

    @Autowired
    lateinit var playedGames: PlayedGames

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
        assertContains(me.get("/statistics/collection").contentAsString, Regex("<dd>0</dd>\\s*<dt>times played"))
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
    fun `the game that was played last comes first, with every place once`() {
        log("Root", "place" to "Bram's", date = "2027-01-03")
        log("Heat", "place" to "Bram's", date = "2027-01-05")
        log("Azul", date = "2027-01-04")
        log("Heat", "place" to "Bram's", date = "2027-01-08")
        log("Heat", "place" to "The café", date = "2027-01-09")
        assertEquals(listOf("Heat", "Azul", "Root"), played().map { it.first })
        assertContains(journal(), " · The café, Bram&#39;s<")
    }

    @Test
    fun `quick taps make one game and one play`() {
        val taps = (1..8).toList().parallelStream().map { playedGames.log("Heat", PlayDetails(LocalDate.of(2027, 1, 10)), owner).getOrNull() }.toList()
        assertEquals(1, taps.toSet().size)
        assertEquals(1, plays.all().size)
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
    fun `a game that was logged twice under other names comes home as one`() {
        val address = "https://boardgamegeek.com/boardgame/366013/heat-pedal-metal"
        listOf(false, true).forEach { choosesNumber ->
            listOf(address, "Heat").forEach { me.post("/plays/new", "game" to it, "date" to "2027-01-05") }
            val (numbered, named) = others.all()
            listOf(numbered to "5", named to "9").forEach { (game, score) -> me.post("/journal/${game.id}/score", "score" to score, "year" to "2027") }
            val chosen = if (choosesNumber) numbered else named
            assertEquals(303, me.post("/games", "name" to "Heat", "bgg" to "366013", "mechanic" to "${mechanic()}", "playedElsewhere" to "${chosen.id}").status)
            val own = games.all().single().id
            assertEquals(2, plays.of(own).size)
            assertEquals(emptyList(), others.all())
            assertEquals(if (choosesNumber) 5 else 9, ratings.perGame().getValue(own).owner?.score)
            startClean()
            me = ownerBrowser()
        }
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
        me.post("/games", "name" to "Heat: Pedal to the Metal", "mechanic" to "${mechanic()}", "playedElsewhere" to "$heat")
        val own = games.all().single().id
        assertEquals(emptyList(), others.all())
        val page = bram.get("/games/$own").contentAsString
        listOf("Heat: Pedal to the Metal", "2 times", "<dd>8</dd>").forEach { assertContains(page, it) }
        assertFalse("Bram&#39;s" in page)
        assertContains(me.get("/games/$own").contentAsString, "Where: Bram&#39;s")
    }

    @Test
    @Covers("play-journal / Bought it in another way", "play-journal / Wants it too")
    fun `the want list and the shelf recognise a game from the journal`() {
        log("Heat")
        assertContains(journal(), ">On the want list<")
        me.post("/wishes", "name" to "Heat", "bgg" to "", "stage" to "TO_LOOK_INTO")
        assertEquals(Stage.TO_LOOK_INTO, wishes.all().single().details.stage)
        assertContains(journal(), ">On your want list<")
        assertEquals(listOf("Heat" to 1), played())

        me.post("/games", "name" to "heat", "mechanic" to "${mechanic()}", "wish" to "${wishes.all().single().id}")
        assertEquals(1, plays.of(games.all().single().id).size)
        assertEquals(emptyList(), others.all())

        log("https://boardgamegeek.com/boardgame/230802/azul")
        val azul = game(GameDetails("Azul, second edition", bggId = 230802))
        assertEquals(1, plays.of(azul).size)
    }

    @Test
    fun `another number is another game, and accents and punctuation make no difference`() {
        log("https://boardgamegeek.com/boardgame/366013/heat")
        game(GameDetails("Heat", bggId = 777))
        assertEquals(1, others.all().size)

        log("Orleans")
        game("Orléans!")
        assertEquals(listOf("Heat"), others.all().map { it.name })
        val europe = game("Ticket to Ride: Europe")
        log("https://boardgamegeek.com/boardgame/14996/ticket-to-ride-europe")
        assertEquals(1, plays.of(europe).size)
    }

    @Test
    @Covers("play-journal / Expansion")
    fun `an expansion is played with its base game`() {
        val everdell = game("Everdell")
        log("Pearlbrook")
        val pearlbrook = games.add(GameDetails("Pearlbrook", bggId = 8), everdell).getOrNull()!!
        log("https://boardgamegeek.com/boardgameexpansion/8/everdell-pearlbrook", date = "2027-01-09")
        assertEquals(listOf(setOf(pearlbrook), setOf(pearlbrook)), plays.of(everdell).map { it.details.expansionIds })
        assertEquals(emptyList(), others.all())
    }

    @Test
    fun `a game that was bought again gets the play`() {
        games.setStatus(game("Azul"), Status.SOLD, false)
        val again = game("Azul")
        log("Azul")
        assertEquals(1, plays.of(again).size)
    }

    @Test
    fun `a wish that arrives under a longer name brings its plays`() {
        log("Heat")
        me.post("/wishes", "name" to "Heat")
        val wish = wishes.all().single().id
        val heat = others.all().single().id
        listOf("/games/new?wish=$wish", "/games/new?playedElsewhere=$heat").forEach {
            val form = me.get(it).contentAsString
            assertContains(form, Regex("name=\"playedElsewhere\"[^>]*value=\"$heat\"|value=\"$heat\"[^>]*name=\"playedElsewhere\""))
            assertContains(form, Regex("name=\"wish\"[^>]*value=\"$wish\"|value=\"$wish\"[^>]*name=\"wish\""))
        }
    }

    @Test
    fun `a new year still shows the last play of the old one, to undo it`() {
        clock.forward(Duration.ofDays(360))
        signIn()
        assertEquals("/journal?year=2027&logged=${"%d"}", log("Heat", date = "2027-12-31").replace(Regex("\\d+$"), "%d"))
        assertContains(journal("?year=2027&logged=${plays.all().single().id}"), "Undo")
        listOf(-1, 2026, 2029).forEach { assertContains(journal("?year=$it"), "What I played in 2028") }
    }

    @Test
    fun `asks for a score when none is chosen`() {
        log("Heat")
        val heat = others.all().single().id
        listOf(emptyArray(), arrayOf("score" to "11")).forEach {
            val address = me.post("/journal/$heat/score", "year" to "2027", *it).redirectedUrl!!
            assertContains(me.get(address.substringBefore('#')).contentAsString, "Choose a score from 1 to 10")
        }
        assertEquals(emptyMap(), ratings.perGame())
    }

    @Test
    fun `a game on the shelf that gets the number also gets the plays`() {
        log("https://boardgamegeek.com/boardgame/7/heat")
        val azul = game("Azul")
        games.change(azul, GameDetails("Azul", mechanic(), bggId = 7))
        assertEquals(emptyList(), others.all())
        assertEquals(1, plays.of(azul).size)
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
        assertEquals("/journal?year=2027", me.post("/plays/${play.id}", "date" to "2027-01-08", "times" to "3", "players" to "${friend("Bram").id}").redirectedUrl)
        assertContains(plays.of(heat).single().details.playerIds, owner.id, "the owner was always there")
        assertEquals(listOf("Heat" to 3, "Root" to 1), played())

        assertEquals("/journal?year=2027", me.post("/plays/${play.id}/delete").redirectedUrl)
        assertEquals(listOf("Root" to 1), played())
        assertEquals(listOf("Root"), others.all().map { it.name })
        assertEquals(404, me.post("/journal/$heat/score", "score" to "8", "year" to "2027").status)
    }

    @Test
    fun `asks for what is missing and keeps the rest`() {
        fun problem(vararg fields: Pair<String, String>) = me.post("/plays/new", "date" to "2027-01-10", *fields).also { assertEquals(422, it.status) }.contentAsString
        assertContains(problem("game" to " ", "place" to "Home"), "Fill in which game you played")
        assertContains(problem("game" to " ", "place" to "Home"), "value=\"Home\"")
        assertContains(problem("game" to "https://boardgamegeek.com/boardgame/5"), "does not contain a name")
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
            assertEquals(listOf("/plays/new", "/wishes/new", "/nights/new", "/games/new"), choices(me.get(it).contentAsString), it)
            assertContains(me.get(it).contentAsString, "popovertarget=\"add\"")
            val page = anna.get(it).contentAsString
            assertEquals(emptyList(), choices(page), it)
            listOf("wish-dialog", "popovertarget=\"add\"").forEach { button -> assertFalse(button in page, it) }
        }
        assertFalse("wish-dialog" in browser().get("/invite").contentAsString)
    }
}
