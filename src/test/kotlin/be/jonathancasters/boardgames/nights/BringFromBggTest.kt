package be.jonathancasters.boardgames.nights

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Browser
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.FakeBgg
import be.jonathancasters.boardgames.bgg.GameCovers
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.OtherGames
import be.jonathancasters.boardgames.games.Status
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class BringFromBggTest : AppTest() {
    @Autowired
    lateinit var nights: GameNights

    @Autowired
    lateinit var others: OtherGames

    @Autowired
    lateinit var covers: GameCovers

    private lateinit var anna: Browser
    private lateinit var bram: Browser
    private lateinit var page: String

    @BeforeEach
    fun invite() {
        FakeBgg.reset()
        clock.forward(Duration.ofDays(day))
        day += 40
        val guests = listOf(friend("Anna"), friend("Bram"))
        page = "/nights/${nights.plan(NightDetails(LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC).plusDays(5), LocalTime.of(20, 0), null, null, guests.map { it.id }.toSet()))}"
        anna = browserOf(guests[0])
        bram = browserOf(guests[1])
    }

    private fun Browser.suggestions(typed: String) =
        Regex("value=\"(\\d+)\"><strong>([^<]*)").findAll(get("$page/brought/suggestions?name=$typed").contentAsString).map { it.groupValues[1].toInt() to it.groupValues[2] }.toList()

    @Test
    @Covers("game-nights / Which Heat", "game-nights / Recognise the box")
    fun `a guest picks the game from BoardGameGeek`() {
        FakeBgg.game(301, "Heat: Pedal to the Metal", players = 1 to 6, playtime = 30 to 60, raters = 900, cover = FakeBgg.picture("heat.png"))
        FakeBgg.game(302, "Heat", raters = 3)
        (303..308).forEach { FakeBgg.game(it, "Heat $it", raters = 1) }
        assertEquals(listOf(301 to "Heat: Pedal to the Metal", 302 to "Heat"), bram.suggestions("heat").take(2))
        assertEquals(5, bram.suggestions("heat").size)
        assertEquals(2, FakeBgg.asked.size, "the answer is kept")
        assertEquals(emptyList(), bram.suggestions("he"))

        assertEquals("$page#voting", bram.post("$page/brought", "name" to "heat", "bgg" to "301").redirectedUrl)
        val seen = anna.get(page).contentAsString
        listOf("<strong>Heat: Pedal to the Metal", "1–6", "30–60 min", "https://boardgamegeek.com/boardgame/301", "20:45").forEach { assertContains(seen, it) }

        val heat = others.all().single().id
        covers.fetchMissing()
        assertContains(anna.get(page).contentAsString, "src=\"/games/$heat/cover?v=301\"")
        assertEquals(listOf(200, 200, 404), listOf(anna, ownerBrowser(), browserOf(friend("Cato"))).map { it.get("/games/$heat/cover").status })
        assertEquals(404, browserOf(friend("Daan")).get("$page/brought/suggestions?name=heat").status)
    }

    @Test
    @Covers("game-nights / Not on BoardGameGeek", "game-nights / BoardGameGeek is away")
    fun `the typed name is good enough`() {
        assertEquals(emptyList(), bram.suggestions("goose"))
        bram.post("$page/brought", "name" to "Grandma's goose game")
        repeat(9) { FakeBgg.troubles += 500 }
        assertEquals(emptyList(), bram.suggestions("root"))
        bram.post("$page/brought", "name" to "Root", "bgg" to "311")
        assertEquals(listOf("Grandma's goose game", "Root"), others.all().map { it.name })
    }

    @Test
    fun `a pasted address gets its real name, and a sold game keeps its number`() {
        FakeBgg.game(321, "Azul", playtime = 30 to 45)
        games.setStatus(game(GameDetails("Azul", bggId = 321)), Status.SOLD, withExpansions = false)
        bram.post("$page/brought", "name" to "https://boardgamegeek.com/boardgame/321")
        val azul = others.all().single()
        assertEquals(listOf<Any?>("Azul", null, 30..45), listOf(azul.name, azul.bggId, azul.playtime))

        FakeBgg.game(322, "Hive", playtime = 20 to 20, cover = FakeBgg.picture("hive.png"))
        bram.post("$page/brought", "name" to "hive")
        anna.post("$page/brought", "name" to "hive", "bgg" to "322")
        assertEquals(null, others.all().last().bggId, "Bram already brings it")
        nights.withdraw(nights.all().single(), others.all().last().id)
        anna.post("$page/brought", "name" to "hive", "bgg" to "322")
        nights.withdraw(nights.all().single(), others.all().last().id)
        covers.fetchMissing()
        assertFalse(322 in covers.known(), "nobody brings it any more")
    }

    private companion object { var day = 400L }
}
