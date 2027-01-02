package be.jonathancasters.boardgames.gifts

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Browser
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.FakeBgg
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.Translated
import be.jonathancasters.boardgames.games.LabelKind
import be.jonathancasters.boardgames.wishes.CampaignAddress
import be.jonathancasters.boardgames.wishes.Stage
import be.jonathancasters.boardgames.wishes.WishDetails
import be.jonathancasters.boardgames.wishes.WishFacts
import be.jonathancasters.boardgames.wishes.Wishes
import org.springframework.beans.factory.annotation.Autowired
import java.math.BigDecimal
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GiftsTest : AppTest() {
    @Autowired
    lateinit var wishes: Wishes

    @Autowired
    lateinit var gifts: Gifts

    @Autowired
    lateinit var facts: WishFacts

    @BeforeTest
    fun startBgg() = FakeBgg.reset()

    private val me by lazy { ownerBrowser() }
    private val friend by lazy { friend("Anna Peeters") }
    private val anna by lazy { browserOf(friend) }
    private val bram by lazy { browserOf(friend("Bram")) }

    private fun wish(name: String, price: Int? = null, stage: Stage = Stage.TO_BUY, bggId: Int? = null, base: Long? = null, campaign: String? = null): Long {
        wishes.add(WishDetails(name, bggId = bggId, baseGameId = base, stage = stage, note = "a secret note", campaign = campaign?.let(CampaignAddress::from), price = price))
        return wishes.all().single { it.details.name == name }.id
    }

    private fun Browser.see(address: String) = get(address).contentAsString

    private fun Browser.ideas(budget: String = "") = see("/gifts?budget=$budget").substringAfter("</form>")

    private fun Browser.rates(game: Long, score: Int) = post("/games/$game/rating", "score" to "$score")

    private fun assertOrder(page: String, vararg names: String) = assertEquals(names.toList(), names.sortedBy { page.indexOf("<h2>$it</h2>").also { at -> assertTrue(at >= 0) } })

    @Test
    @Covers("gifts / For sale", "gifts / Cannot be wrapped")
    fun `suggests only what can be wrapped, without the note`() {
        wish("Heat", price = 60)
        wish("Ark Nova", stage = Stage.ON_ITS_WAY)
        wish("Root", stage = Stage.TO_LOOK_INTO)
        wish("Dragon Eclipse", campaign = "https://gamefound.com/projects/maker/dragon")
        assertFalse("Heat" in anna.see("/gifts"))
        val page = anna.ideas()
        listOf("Heat", "About € 60", "bordspelprijzen.nl/item/search?search=Heat").forEach { assertContains(page, it) }
        listOf("Ark Nova", "Root", "Dragon Eclipse", "secret").forEach { assertFalse(it in page, it) }
    }

    @Test
    @Covers("gifts / Budget", "gifts / Unknown price")
    fun `stays within the budget and says what it left out`() {
        wish("Heat", price = 40)
        wish("Root", price = 41)
        wish("Ark Nova")
        val page = anna.ideas("40")
        assertContains(page, "<h2>Heat</h2>")
        listOf("Root", "Ark Nova").forEach { assertFalse(it in page, it) }
        assertContains(page, "I don’t know what it costs (1)")
        assertContains(anna.ideas("10"), "Nothing fits that budget")
        assertFalse("what it costs (" in anna.ideas())
    }

    @Test
    @Covers("gifts / Taste of the friend", "gifts / Expansion of a favourite", "gifts / Own name for a mechanic")
    fun `puts first what the friend would like, with what BoardGameGeek knows`() {
        val azul = game(GameDetails("Azul", mechanicId = mechanic("Tile placement"), complexity = BigDecimal("1.8")))
        val uno = game(GameDetails("Uno", mechanicId = mechanic("Trick-taking and card play"), complexity = BigDecimal("1.1")))
        val wingspan = game(GameDetails("Wingspan", mechanicId = mechanic("Engine building")))
        anna.rates(azul, 10)
        anna.rates(uno, 2)
        anna.rates(wingspan, 9)
        wish("A card game", bggId = 901)
        wish("Calico", bggId = 902)
        wish("Oceania", base = wingspan)
        FakeBgg.game(901, "A card game", weight = "1.1", mechanics = listOf("Trick-taking"))
        FakeBgg.game(902, "Calico", weight = "1.8", mechanics = listOf("Tile Placement"))
        repeat(2) { facts.learn() }
        assertEquals(1, FakeBgg.asked.size)

        val tiles = labels.all(LabelKind.MECHANICS).single { it.id == mechanic("Tile placement") }
        labels.rename(LabelKind.MECHANICS, tiles.id, Translated("Puzzling", "Puzzelen"))
        val page = anna.ideas().also { labels.rename(LabelKind.MECHANICS, tiles.id, tiles.names) }
        assertOrder(page, "Oceania", "Calico", "A card game")
        listOf("You love Wingspan", "Looks like Azul, which you love", "2–4").forEach { assertContains(page, it) }
        assertFalse("Looks like Uno" in page)
    }

    @Test
    @Covers("gifts / Most wanted")
    fun `puts first what the owner wants most of all`() {
        wish("Ark Nova")
        me.post("/wishes/${wish("Heat")}/favourite", "favourite" to "true")
        val page = anna.ideas()
        assertOrder(page, "Heat", "Ark Nova")
        assertContains(page, "Jonathan wants this one most of all")
    }

    @Test
    @Covers("gifts / Chosen", "gifts / Same moment", "gifts / Change of mind")
    fun `who chose first gives it, and the owner sees no difference`() {
        val heat = wish("Heat")
        fun mine() = listOf("/", "/wishes", "/people", "/people/${friend.id}").map { me.see(it).replace(Regex("<input type=\"hidden\"[^>]*>"), "") }
        anna.see("/")
        bram.see("/")
        val before = mine()

        assertEquals("/gifts?chosen", anna.post("/gifts/wishes/$heat").redirectedUrl)
        assertEquals("/gifts?gone", bram.post("/gifts/wishes/$heat").redirectedUrl)
        assertFalse("Heat" in bram.ideas())
        assertContains(anna.see("/gifts"), "You’re giving")
        assertEquals(before, mine())

        val gift = gifts.of(friend).single()
        bram.post("/gifts/${gift.id}/leave")
        assertEquals(1, gifts.of(friend).size)
        anna.post("/gifts/${gift.id}/leave")
        assertContains(bram.ideas(), "Heat")
    }

    @Test
    @Covers("gifts / Bought it himself")
    fun `warns who gives something that the owner got in another way`() {
        val heat = wish("Heat")
        val root = wish("Root")
        listOf(heat, root).forEach { anna.post("/gifts/wishes/$it") }
        assertFalse("has this one by now" in anna.see("/gifts"))
        wishes.remove(heat)
        assertEquals(1, Regex("has this one by now").findAll(anna.see("/gifts")).count())
        me.post("/wishes/$root/stage", "stage" to "ON_ITS_WAY")
        assertEquals(2, Regex("has this one by now").findAll(anna.see("/gifts")).count())
        assertEquals("/gifts?gone", bram.post("/gifts/wishes/$root").redirectedUrl)
    }

    @Test
    fun `a wish about another game forgets what it knew`() {
        val id = wish("Calico", bggId = 903)
        FakeBgg.game(903, "Calico", mechanics = listOf("Tile Placement"))
        facts.learn()
        assertEquals(listOf("Tile Placement"), wishes.find(id)!!.facts.mechanics)
        wishes.change(id, wishes.find(id)!!.details.copy(bggId = 904))
        assertEquals(emptyList(), wishes.find(id)!!.facts.mechanics)
    }

    @Test
    fun `whoever cannot come in any more gives nothing either`() {
        val heat = wish("Heat")
        anna.post("/gifts/wishes/$heat")
        invites.removeAccess(friend)
        assertContains(bram.ideas(), "Heat")
    }

    @Test
    fun `shows five ideas, and does not fail when one has just gone`() {
        val ids = (1..6).map { wish("Game $it") }
        assertEquals(5, Regex("<h2>Game").findAll(anna.ideas()).count())
        val gone = wishes.find(ids.first())!!
        wishes.remove(gone.id)
        assertFalse(gifts.choose(friend, gone))
    }

    @Test
    fun `one strange answer does not keep the others from being known`() {
        listOf("Calico" to 905, "Cascadia" to 906).forEach { (name, id) ->
            wish(name, bggId = id)
            FakeBgg.game(id, name, mechanics = listOf("Tile Placement"))
        }
        FakeBgg.nonsense = "<items"
        repeat(2) { facts.learn() }
        FakeBgg.nonsense = null
        repeat(2) { facts.learn() }
        assertEquals(listOf(emptyList(), listOf("Tile Placement")), wishes.all().map { it.facts.mechanics })
    }
}
