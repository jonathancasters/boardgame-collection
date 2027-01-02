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
import kotlin.test.assertTrue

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
    private val date get() = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC).plusDays(5)

    @BeforeEach
    fun invite() {
        FakeBgg.reset()
        clock.forward(Duration.ofDays(day))
        day += 40
        val guests = listOf(friend("Anna"), friend("Bram"))
        page = "/nights/${nights.plan(NightDetails(date, LocalTime.of(20, 0), null, null, guests.map { it.id }.toSet()))}"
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

        game(GameDetails("Azul", bggId = 309)).let { nights.propose(nights.all().single(), it) }
        FakeBgg.game(309, "Azul", cover = FakeBgg.picture("azul.png"))
        val heat = others.all().single().id
        covers.fetchMissing()
        val withCovers = anna.get(page).contentAsString
        assertContains(withCovers, "src=\"$page/games/$heat/cover?v=301\"")
        assertContains(withCovers, "/cover?v=309\"")
        val cato = friend("Cato").also { nights.plan(NightDetails(date, null, null, null, setOf(it.id))) }
        fun seenBy(browser: Browser, address: String = "$page/games/$heat/cover") = browser.get(address).status
        assertEquals(listOf(200, 200, 404, 404), listOf(anna, ownerBrowser(), browserOf(cato)).map { seenBy(it) } + seenBy(anna, "/games/$heat/cover"))
        assertEquals(404, seenBy(browserOf(cato), "$page/brought/suggestions?name=heat"))
        bram.post("$page/answer", "answer" to "NO")
        assertEquals(404, seenBy(anna))
    }

    @Test
    fun `offers suggestions while typing, and a button that stays in its place`() {
        val form = bram.get(page).contentAsString.substringAfter("id=\"bring\"")
        assertContains(form, "data-hx-get=\"$page/brought/suggestions\"")
        assertTrue(form.indexOf("<button") < form.indexOf("id=\"suggestions\""))
    }

    @Test
    fun `asks little, and nothing for a while when BoardGameGeek is away`() {
        FakeBgg.troubles += 429
        listOf("one", "two", "three").forEach { assertEquals(emptyList(), bram.suggestions(it)) }
        assertEquals(1, FakeBgg.asked.size)
        FakeBgg.game(331, "Four")
        clock.forward(Duration.ofSeconds(61))
        assertEquals(listOf(331 to "Four"), bram.suggestions("four"))
    }

    @Test
    fun `the journal of the owner stays as it is`() {
        ownerBrowser().post("/plays/new", "game" to "Heat", "date" to date.minusDays(5).toString(), "minutes" to "100")
        val before = others.all().single()
        FakeBgg.game(341, "HEAT", playtime = 20 to 20)
        bram.post("$page/brought", "name" to "heat", "bgg" to "341")
        assertEquals(before, others.all().single())
        assertContains(anna.get(page).contentAsString, "20 min")
        bram.post("$page/brought/${before.id}/remove")
        assertEquals(before, others.all().single())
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
    fun `a pasted address gets its real name, and nothing tells that the owner sold it`() {
        FakeBgg.game(321, "Azul", playtime = 30 to 45)
        games.setStatus(game(GameDetails("Azul", bggId = 321)), Status.SOLD, withExpansions = false)
        bram.post("$page/brought", "name" to "https://boardgamegeek.com/boardgame/321")
        val link = LinkedGame(321, "Azul", 2..4, 30..45, "1.77".toBigDecimal())
        assertEquals(link, brought("Azul").link)

        FakeBgg.reset()
        clock.forward(Duration.ofDays(2))
        bram.post("$page/brought", "name" to "https://boardgamegeek.com/boardgame/321/something-silly")
        assertEquals(link, nights.all().single().brought.values.last().link, "an address alone does not change what is known")
    }

    @Test
    fun `links a game after all, and forgets the cover when nobody brings it any more`() {
        FakeBgg.game(322, "Hive", cover = FakeBgg.picture("hive.png"))
        bram.post("$page/brought", "name" to "hive")
        anna.post("$page/brought", "name" to "hive", "bgg" to "322")
        assertEquals(null, brought("hive").link, "Anna does not bring it")
        bram.post("$page/brought", "name" to "hive", "bgg" to "322")
        bram.post("$page/brought", "name" to "hive")
        assertEquals(322, brought("hive").link?.bggId)
        covers.fetchMissing()
        assertEquals(setOf(322), covers.known())
        nights.withdraw(nights.all().single(), others.all().single().id)
        covers.fetchMissing()
        assertEquals(emptySet(), covers.known())
    }

    private fun brought(name: String) = nights.all().single().brought.getValue(others.all().single { it.name == name }.id)

    private companion object { var day = 400L }
}
