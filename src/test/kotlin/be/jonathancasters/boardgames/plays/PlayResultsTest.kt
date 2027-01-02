package be.jonathancasters.boardgames.plays

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.LabelKind
import be.jonathancasters.boardgames.people.Person
import org.springframework.beans.factory.annotation.Autowired
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class PlayResultsTest : AppTest() {
    @Autowired
    lateinit var plays: Plays

    private val browser by lazy { ownerBrowser() }
    private val anna by lazy { friend("Anna") }
    private val bram by lazy { friend("Bram") }

    private fun log(game: Long, vararg players: Person, day: Int = 10, expansions: Set<Long> = emptySet()): Long =
        plays.add(game, PlayDetails(LocalDate.of(2027, 1, day), expansionIds = expansions, playerIds = players.map { it.id }.toSet()))

    private fun finish(play: Long, vararg fields: Pair<String, String>) = browser.post("/plays/$play/result", *fields)

    private fun crown(vararg people: Person) = people.map { "winners" to "${it.id}" }.toTypedArray()

    private fun points(vararg scores: Pair<Person, Int>, lowestWins: Boolean = false) =
        arrayOf("lowestWins" to "$lowestWins", *scores.map { (person, points) -> "points[${person.id}]" to "$points" }.toTypedArray())

    private fun resultOf(play: Long) = plays.find(play)?.result

    private fun winnersOf(play: Long) = (resultOf(play) as? Competed)?.winners

    private fun hallOfFame(game: Long, person: Person) =
        browserOf(person).get("/games/$game").contentAsString.substringAfter("id=\"winners\"", "").substringBefore("</section>").replace("</dt>", " ").replace(Regex("<[^>]+>"), "").replace(Regex("\\s+"), " ")

    @Test
    @Covers("play-results / One tap", "play-results / Together in first place", "play-results / Once more")
    fun `after logging, the app asks who won`() {
        val skyjo = game("Skyjo")
        val pack = expansion(skyjo, "Action")
        val asked = browser.post("/games/$skyjo/plays", "date" to "2027-01-09", "players" to "${anna.id}", "players" to "${bram.id}", "expansions" to "$pack").redirectedUrl!!
        val page = browser.get(asked).contentAsString
        listOf("Who won Skyjo?", "Anna won", "Bram won", "Undo", "Skip").forEach { assertContains(page, it) }

        val play = plays.of(skyjo).single().id
        val after = browser.get(finish(play, *crown(anna)).redirectedUrl!!).contentAsString
        assertEquals(setOf(anna.id), winnersOf(play))
        val again = Regex("href=\"([^\"]+)\">Played it again").find(after)!!.groupValues[1].replace("&amp;", "&")
        val form = browser.get(again).contentAsString
        assertContains(form, "value=\"2027-01-09\"")
        assertEquals(setOf(pack, anna.id, bram.id), Regex("<input[^>]*name=\"(players|expansions)\"[^>]*>").findAll(form).filter { "checked" in it.value }.map { Regex("value=\"(\\d+)").find(it.value)!!.groupValues[1].toLong() }.toSet())

        finish(play, *crown(anna, bram))
        assertEquals(setOf(anna.id, bram.id), winnersOf(play))

        browser.post("/games/$skyjo/plays", "date" to "2027-01-09", "players" to "${anna.id}", "players" to "${bram.id}", "expansions" to "$pack")
        assertEquals(listOf(null, setOf(anna.id, bram.id)), plays.of(skyjo).map { winnersOf(it.id) }, "quickly again is no double tap")
    }

    @Test
    fun `a game of somebody else is asked about too, and a play without players is not`() {
        assertContains(browser.post("/plays/new", "game" to "Heat", "date" to "2027-01-09", "players" to "${anna.id}").redirectedUrl!!, "/result")
        val heat = db.sql("select id from games where name = 'Heat'").query(Long::class.java).single()
        val play = plays.of(heat).single().id
        val journal = browser.get(finish(play, *crown(anna)).redirectedUrl!!).contentAsString
        assertContains(journal, "/plays/new?game=Heat&amp;players=")

        val azul = game()
        assertFalse("result" in browser.post("/games/$azul/plays", "date" to "2027-01-09").redirectedUrl!!)
        assertEquals(404, browser.get("/plays/${plays.of(azul).single().id}/result").status)
        assertFalse("result" in browser.post("/games/$azul/plays", "date" to "2027-01-08", "players" to "${anna.id}", "times" to "2").redirectedUrl!!)
    }

    @Test
    @Covers("play-results / Somebody else", "play-results / Only a loser")
    fun `somebody who is not in the app can win, and nobody too`() {
        val azul = game()
        val play = log(azul, anna, bram)
        finish(play, "otherWon" to "true", "others" to "0")
        assertEquals<Any?>(Competed(mapOf(anna.id to Standing(), bram.id to Standing()), othersWon = 1) to 1, plays.find(play)!!.let { it.result to it.others })
        assertContains(hallOfFame(azul, anna), "Won last somebody else")

        finish(play, "others" to "2")
        assertEquals(null to 2, plays.find(play)!!.let { it.result to it.others })
        assertEquals("", hallOfFame(azul, anna))
        assertContains(browser.get("/plays/${log(azul, anna, bram)}/result").contentAsString, Regex("id=\"others\"[^>]*value=\"2\""), "the others are still there")
    }

    @Test
    @Covers("play-results / Later", "play-results / Corrected date", "play-results / Twice in one record", "play-results / Was not there")
    fun `a result can come later, and survives a correction`() {
        val azul = game()
        val play = log(azul, anna, bram)
        assertContains(browser.get("/games/$azul").contentAsString, Regex("/plays/$play/result\"[^>]*>Who won?"))
        finish(play, *points(anna to 72, bram to 65))
        val result = resultOf(play)

        fun correct(vararg players: Person, times: Int = 1) =
            browser.post("/plays/$play", "date" to "2027-01-08", "times" to "$times", *players.map { "players" to "${it.id}" }.toTypedArray())
        correct(anna, bram)
        assertEquals(result to LocalDate.of(2027, 1, 8), plays.find(play)!!.let { it.result to it.details.date })

        val refused = correct(anna, bram, times = 2)
        assertEquals(422, refused.status)
        assertContains(refused.contentAsString, "Log the other times apart")

        correct(anna, bram, owner)
        assertEquals(mapOf(anna.id to Standing(1, 72), bram.id to Standing(2, 65), owner.id to Standing()), (resultOf(play) as Competed).standings)
        finish(play, *crown(anna), *points(anna to 72, bram to 65))
        assertEquals("/plays/$play/result?logged=false", correct(bram, owner).redirectedUrl)
        assertNull(resultOf(play))
    }

    @Test
    fun `somebody who is left alone did not win from anyone`() {
        val play = log(game(), anna, bram)
        finish(play, *crown(anna))
        browser.post("/plays/$play", "date" to "2027-01-10", "times" to "1", "players" to "${anna.id}")
        assertNull(resultOf(play))
        assertContains(finish(play, *crown(anna)).contentAsString, "Fill in how many others played too")
        finish(play, *crown(anna), "others" to "1")
        assertEquals(setOf(anna.id), winnersOf(play))
    }

    @Test
    @Covers("play-results / Lowest wins")
    fun `the app asks once which score wins`() {
        val skyjo = game("Skyjo")
        val first = log(skyjo, anna, bram, day = 2)
        val scores = points(anna to -3, bram to 30).drop(1).toTypedArray()
        assertContains(finish(first, *scores).contentAsString, "the highest or the lowest?")
        finish(first, *points(anna to -3, bram to 30))
        assertEquals(setOf(bram.id), winnersOf(first))

        val second = log(skyjo, anna, bram)
        finish(second, *points(anna to 40, bram to 30, lowestWins = true))
        assertEquals(listOf(setOf(anna.id), setOf(bram.id)), listOf(first, second).map(::winnersOf), "the first play follows")
        assertContains(hallOfFame(skyjo, bram), "Best score -3, Anna")
        assertContains(browser.get("/plays/${log(skyjo, anna, bram, day = 3)}/result").contentAsString, Regex("value=\"true\"[^>]*checked|checked[^>]*value=\"true\""))
    }

    @Test
    @Covers("play-results / Corrected score")
    fun `a corrected score moves the places that followed from the scores`() {
        val azul = game()
        val play = log(azul, anna, bram, owner)
        fun correct(annas: Int, brams: Int, owners: Int, vararg winners: Person): List<Int?> {
            val shown = (resultOf(play) as? Competed)?.standings.orEmpty().mapNotNull { (id, it) -> it.place?.takeIf { place -> place > 1 }?.let { place -> "places[$id]" to "$place" } }
            finish(play, *crown(*winners), *points(anna to annas, bram to brams, owner to owners), *shown.toTypedArray())
            return listOf(anna, bram, owner).map { (resultOf(play) as Competed).standings.getValue(it.id).place }
        }
        assertEquals(listOf<Int?>(1, 2, 3), correct(72, 65, 40))
        assertEquals(listOf<Int?>(2, 1, 3), correct(72, 80, 40, anna))
        assertEquals(listOf<Int?>(2, 3, 1), correct(72, 60, 40, owner), "a crown from the owner")
        assertEquals(listOf<Int?>(3, 2, 1), correct(72, 90, 40, owner), "stays")
        assertEquals(listOf<Int?>(1, 2, 1), correct(72, 90, 40, owner, anna).let { (annas, brams, owners) -> listOf(annas, brams?.minus(1), owners) })
    }

    @Test
    fun `a ticked crown counts when the scores cannot decide any more`() {
        val play = log(game(), anna, bram)
        finish(play, *points(anna to 72, bram to 65))
        assertEquals(303, finish(play, *crown(anna), *points(anna to 72, bram to 65), "others" to "2").status)
        assertEquals(setOf(anna.id), winnersOf(play))
        assertContains(finish(play, *crown(anna), *points(anna to 72, bram to 65), "places[${bram.id}]" to "0").contentAsString, Regex("id=\"with-places\"[^>]*checked"))
    }

    @Test
    fun `undo is only for a play that was just logged`() {
        val play = log(game(), anna, bram)
        assertFalse("Undo" in browser.get("/plays/$play/result").contentAsString)
        val refused = finish(play, "points[${anna.id}]" to "many").contentAsString
        assertFalse("Undo" in refused)
        assertContains(refused, "together=true&amp;logged=false")
        assertContains(browser.post("/plays/$play/result?logged=true", "points[${anna.id}]" to "many").contentAsString, "Undo")
    }

    @Test
    @Covers("play-results / Scores without a winner")
    fun `without all scores the app asks who won`() {
        val play = log(game(), anna, bram)
        assertContains(finish(play, "points[${bram.id}]" to "65", "lowestWins" to "false").contentAsString, "Who won? Tap a crown")
        assertContains(finish(play, *points(anna to 72, bram to 65), "others" to "1").contentAsString, "Who won? Tap a crown")
    }

    @Test
    fun `what cannot be right is asked again, and nothing typed is lost`() {
        val play = log(game(), anna, bram)
        listOf("points[${anna.id}]" to "many", "places[${anna.id}]" to "0", "others" to "21").forEach { (field, typed) ->
            val refused = finish(play, *crown(bram), field to typed)
            assertEquals(422, refused.status, field)
            assertContains(refused.contentAsString, "value=\"$typed\"")
        }
        finish(play, *crown(bram), "winners" to "${owner.id}", "points[${owner.id}]" to "5")
        assertEquals(mapOf(anna.id to Standing(), bram.id to Standing(1, isGiven = true)), (resultOf(play) as Competed).standings, "only who played")
    }

    @Test
    @Covers("play-results / Pandemic", "play-results / Traitor")
    fun `against the game`() {
        val pandemic = game(GameDetails("Pandemic", extraMechanicIds = setOf(labels.all(LabelKind.MECHANICS).single { it.code == "COOPERATIVE" }.id)))
        fun ask(play: Long, more: String = "") = browser.get("/plays/$play/result$more").contentAsString
        val first = log(pandemic, anna, bram, day = 2)
        assertContains(ask(first), "Did you beat Pandemic?")
        finish(first, "together" to "true", "ending" to "WON", "sharedPoints" to "21")
        assertEquals(Together(Ending.WON, 21), resultOf(first))
        assertContains(hallOfFame(pandemic, anna), "Beaten 1 of 1 Best score 21 2 Jan 2027")

        val traitor = log(pandemic, anna, bram, day = 3)
        assertContains(ask(traitor, "?together=false"), "Who won Pandemic?")
        finish(traitor, *crown(anna))
        assertContains(ask(log(pandemic, anna, bram, day = 4)), "Who won Pandemic?", message = "like the last time")

        val wingspan = game("Wingspan")
        val alone = log(wingspan, owner)
        assertContains(ask(alone), "Did you beat Wingspan?")
        finish(alone, "together" to "true", "sharedPoints" to "80")
        assertEquals(Together(Ending.SCORED, 80), resultOf(alone))
        finish(alone, "together" to "true")
        assertNull(resultOf(alone))
        assertContains(ask(log(wingspan, anna, bram)), "Who won Wingspan?")
    }

    @Test
    @Covers("play-results / Who is the champion", "play-results / Too early", "play-results / Who came last", "play-tracking / Friend views a game")
    fun `friends see who won, and only who was there sees the rest`() {
        val cato = friend("Cato")
        val azul = game()
        finish(log(azul, anna, bram, day = 2), *points(anna to 72, bram to 65))
        finish(log(azul, anna, bram, day = 3), *points(anna to 81, bram to 40))
        assertEquals(" Hall of fame Won last Anna 3 Jan 2027 Best score 81, Anna 3 Jan 2027 ", hallOfFame(azul, cato).substringAfter(">"))
        finish(log(azul, anna, owner, day = 4), *crown(owner))
        finish(log(azul, anna, owner, day = 5), *crown(anna))

        val page = browserOf(cato).get("/games/$azul").contentAsString
        assertContains(hallOfFame(azul, cato), "Won most often Anna 3 of 4")
        assertFalse("Bram" in page || "65" in hallOfFame(azul, cato))
        val withBram = hallOfFame(azul, bram)
        listOf("When you played along", "Anna 72 2. Bram 65").forEach { assertContains(withBram, it) }
        assertFalse("4 January" in withBram)
        assertContains(hallOfFame(azul, anna), "Won last you")
    }

    @Test
    @Covers("play-results / High score")
    fun `the best score comes with its expansions`() {
        val everdell = game("Everdell")
        val pearlbrook = expansion(everdell, "Pearlbrook")
        finish(log(everdell, anna, bram, expansions = setOf(pearlbrook)), *points(anna to 98, bram to 60))
        assertContains(hallOfFame(everdell, friend("Cato")), "Best score 98, Anna 10 Jan 2027, with Pearlbrook")

        finish(log(everdell, anna, bram, day = 9), *points(anna to 99, bram to 60))
        assertContains(hallOfFame(everdell, bram), "Best score 99, Anna 9 Jan 2027 ")
    }

    @Test
    @Covers("play-results / Removed friend")
    fun `a removed friend becomes somebody who is not in the app`() {
        val azul = game()
        val (won, lost) = log(azul, anna, bram, day = 2) to log(azul, anna, bram, day = 3)
        finish(won, *crown(anna))
        finish(lost, *crown(bram))
        browser.post("/people/${anna.id}/forget")
        assertContains(hallOfFame(azul, friend("Cato")), "Won last Bram")
        assertEquals(listOf(1 to 1, 1 to 0), listOf(won, lost).map { id -> plays.find(id)!!.let { it.others to (it.result as Competed).othersWon } })
        finish(won, "otherWon" to "true", "others" to "1")
        assertEquals(1, (resultOf(won) as Competed).othersWon)
    }

    @Test
    fun `a game that comes home keeps which score wins`() {
        browser.post("/plays/new", "game" to "Skyjo", "date" to "2027-01-09", "players" to "${anna.id}")
        val elsewhere = db.sql("select id from games where name = 'Skyjo'").query(Long::class.java).single()
        finish(plays.of(elsewhere).single().id, *points(anna to 3, owner to 30, lowestWins = true))
        assertEquals(true, plays.lowestWins(game("Skyjo")))
    }
}
