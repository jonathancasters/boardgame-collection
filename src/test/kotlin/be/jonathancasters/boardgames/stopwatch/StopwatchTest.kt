package be.jonathancasters.boardgames.stopwatch

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.nights.Answer
import be.jonathancasters.boardgames.nights.GameNights
import be.jonathancasters.boardgames.nights.NightDetails
import be.jonathancasters.boardgames.plays.PlayDetails
import be.jonathancasters.boardgames.plays.Plays
import org.springframework.beans.factory.annotation.Autowired
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class StopwatchTest : AppTest() {
    @Autowired
    lateinit var stopwatch: Stopwatch

    @Autowired
    lateinit var plays: Plays

    @Autowired
    lateinit var nights: GameNights

    private val me by lazy { ownerBrowser() }
    private val anna by lazy { friend("Anna") }
    private val today: LocalDate get() = LocalDate.ofInstant(clock.instant(), ZoneId.of("Europe/Brussels"))

    private fun see(address: String) = me.get(address).contentAsString

    private fun pass(minutes: Long) = clock.forward(Duration.ofMinutes(minutes))

    private fun addressIn(page: String) = Regex("formaction=\"(/stopwatch[^\"]+)\"").find(page)!!.groupValues[1].replace("&amp;", "&")

    @Test
    @Covers("playtimes / Time it on a game night", "playtimes / Saved")
    fun `times a game on a game night, up to the saved play`() {
        val heat = game("Heat")
        val bram = friend("Bram")
        val night = nights.plan(NightDetails(today, null, null, null, setOf(anna.id, bram.id)))
        nights.propose(nights.find(night)!!, heat)
        nights.answer(nights.find(night)!!, anna, Answer.YES)
        val day = today

        assertEquals("/stopwatch", me.post(addressIn(see("/nights/$night"))).redirectedUrl)
        pass(72)
        listOf("/", "/nights/$night", "/stopwatch").forEach { assertContains(see(it), "1h12</b>") }
        assertFalse("Start the stopwatch" in see("/nights/$night"))
        listOf("/", "/nights/$night").forEach { assertFalse("stopwatch" in browserOf(anna).get(it).contentAsString, it) }

        val form = me.post("/stopwatch/stop").redirectedUrl!!
        pass(5)
        val page = see(form)
        assertContains(page, Regex("name=\"minutes\"[^>]*value=\"72\""))
        assertEquals(setOf(owner.id, anna.id), Regex("<input name=\"players\"[^>]*>").findAll(page).filter { "checked" in it.value }.map { Regex("value=\"(\\d+)").find(it.value)!!.groupValues[1].toLong() }.toSet())
        assertContains(page, "value=\"$day\"")

        me.post("/games/$heat/plays", "date" to "$day")
        assertContains(see("/games/$heat"), "1h12</b>", message = "another play keeps the time")
        assertEquals(422, me.post("/games/$heat/plays", "date" to "$day", "minutes" to "0").status)
        me.post("/games/$heat/plays", "date" to "$day", "players" to "${anna.id}", "minutes" to "70")
        assertEquals(70, plays.of(heat).first().details.minutes)
        assertNull(stopwatch.now())
    }

    @Test
    @Covers("playtimes / Stopped too early", "playtimes / Started by mistake")
    fun `goes on after a mistake, or is thrown away`() {
        val (heat, root) = game("Heat") to game("Root")
        me.post("/stopwatch?game=$heat")
        me.post("/stopwatch?game=$root")
        assertEquals(heat, stopwatch.now()!!.gameId)
        pass(30)
        me.post("/stopwatch/stop")
        pass(10)
        assertContains(see("/stopwatch"), "30 min</b>")
        me.post("/stopwatch/continue")
        assertContains(see("/stopwatch"), "40 min</b>")

        me.post("/stopwatch/clear")
        assertEquals("/", me.get("/stopwatch").redirectedUrl)
        assertEquals("/", me.post("/stopwatch/stop").redirectedUrl)
        assertEquals(0, plays.of(root).size)
        assertEquals(404, me.post("/stopwatch?game=${expansion(heat, "Heavy Rain")}").status)
    }

    @Test
    @Covers("playtimes / Forgotten")
    fun `says nothing about a time that cannot be right`() {
        me.post("/stopwatch?game=${game("Heat")}")
        pass(24 * 60)
        assertContains(me.post("/stopwatch/stop").redirectedUrl!!, "minutes=1440")
        me.post("/stopwatch/continue")
        pass(1)
        assertFalse("minutes" in me.post("/stopwatch/stop").redirectedUrl!!)
    }

    @Test
    @Covers("playtimes / Game night")
    fun `a game night and the game page use the measured times`() {
        val heat = game(GameDetails("Heat", playtime = 30..60))
        val bram = friend("Bram")
        listOf(120, 70, 80).forEachIndexed { day, minutes -> plays.add(heat, PlayDetails(LocalDate.of(2027, 1, 1 + day), playerIds = setOf(owner.id, anna.id, bram.id), minutes = minutes)) }
        fun night(vararg guests: Long) = nights.plan(NightDetails(today.plusDays(9), LocalTime.of(20, 0), null, null, guests.toSet())).also { nights.propose(nights.find(it)!!, heat) }
        assertContains(see("/nights/${night(anna.id, bram.id)}"), "21:30")
        assertContains(see("/nights/${night(anna.id)}"), "21:15")
        assertContains(browserOf(anna).get("/games/$heat").contentAsString, "75 min with 3")
    }

    @Test
    fun `a game that ends after midnight belongs to the evening before`() {
        val heat = game("Heat")
        val night = nights.plan(NightDetails(today, null, null, null, setOf(anna.id))).also { nights.propose(nights.find(it)!!, heat) }
        val day = today
        clock.forward(Duration.between(clock.instant(), day.plusDays(1).atStartOfDay(ZoneId.of("Europe/Brussels"))) - Duration.ofMinutes(20))
        me.post(addressIn(see("/nights/$night")))
        pass(50)
        assertContains(me.post("/stopwatch/stop").redirectedUrl!!, "date=$day&minutes=50")
        me.post("/plays/new", "game" to "heat", "date" to "$day", "minutes" to "50")
        assertNull(stopwatch.now())
        assertContains(see("/nights/$night"), "/stopwatch?game=$heat")
    }
}
