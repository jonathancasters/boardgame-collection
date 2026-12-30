package be.jonathancasters.boardgames.wishes

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Browser
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.FakeGamefound
import be.jonathancasters.boardgames.games.GameDetails
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The test clock starts on 10 January 2027 at 20:00 in Brussels. */
class WishesTest : AppTest() {
    @Autowired
    lateinit var wishes: Wishes

    @Autowired
    lateinit var campaigns: Campaigns

    @BeforeEach
    fun emptyGamefound() = FakeGamefound.reset()

    private val hubworld = "https://gamefound.com/projects/maker/hubworld"

    private fun Browser.wantList(): String = get("/wishes").contentAsString

    private fun Browser.wish(vararg fields: Pair<String, String>): String {
        assertEquals("/wishes", post("/wishes", *fields).redirectedUrl)
        return wantList()
    }

    @Test
    @Covers("want-list / Only a name", "want-list / Not on BGG yet", "want-list / Friend looks around")
    fun `a name is enough, and friends never see it`() {
        val list = ownerBrowser().wish("name" to "Heat & Co")
        assertContains(list, "Heat &amp; Co")
        assertContains(list, ">Search on BoardGameGeek<")
        assertContains(list, "https://boardgamegeek.com/geeksearch.php?action=search&amp;objecttype=boardgame&amp;q=Heat%20%26%20Co")
        assertContains(list, "https://bordspelprijzen.nl/item/search?search=Heat%20%26%20Co")

        val anna = browserOf(friend())
        assertEquals(403, anna.get("/wishes").status)
        assertFalse("Heat" in anna.get("/").contentAsString)
        assertFalse("/wishes" in anna.get("/").contentAsString)
    }

    @Test
    @Covers("want-list / Wanted expansion", "want-list / Backed campaign", "want-list / Own shops")
    fun `shows everything that is known about a wish`() {
        val azul = game("Azul")
        val list = ownerBrowser().wish(
            "name" to "Crystal Mosaic", "base" to "$azul", "bgg" to "https://boardgamegeek.com/boardgameexpansion/287941/azul-crystal-mosaic",
            "stage" to "ON_ITS_WAY", "expected" to "spring 2027", "note" to "With the overlays",
            "shops" to "https://www.shop.example/azul\n\nother.example/p/1",
        )
        listOf(
            "Expansion of Azul", "https://boardgamegeek.com/boardgameexpansion/287941\"", "Expected: spring 2027", "With the overlays",
            ">BoardGameGeek<", "href=\"https://www.shop.example/azul\">shop.example<", "href=\"https://other.example/p/1\">other.example<",
        ).forEach { assertContains(list, it) }
        assertContains(list, "On its way")
        assertFalse("Still to find" in list)
        assertFalse("Compare prices" in list)
    }

    @Test
    @Covers("want-list / Not an address")
    fun `explains what is wrong and keeps the rest`() {
        val owner = ownerBrowser()
        assertContains(owner.get("/wishes/new").contentAsString, "A name is enough")
        val answer = owner.post("/wishes", "name" to "Heat", "shops" to "the shop around the corner", "note" to "Red one")
        assertEquals(422, answer.status)
        listOf("Use one web address per line", "value=\"Heat\"", "the shop around the corner", "Red one").forEach { assertContains(answer.contentAsString, it) }
        assertEquals(emptyList(), wishes.all())
    }

    @Test
    fun `a wish can be changed and removed`() {
        val owner = ownerBrowser()
        owner.wish("name" to "Heat", "gamefound" to hubworld, "bgg" to "366013", "expected" to "soon", "shops" to "https://a.example/x\nhttps://b.example/y", "note" to "Nice")
        val id = wishes.all().single().id
        val form = owner.get("/wishes/$id").contentAsString
        listOf("value=\"Heat\"", "value=\"$hubworld\"", "value=\"366013\"", "value=\"soon\"", "https://a.example/x\nhttps://b.example/y", "Nice").forEach { assertContains(form, it) }

        owner.post("/wishes/$id", "name" to "Heat: Pedal to the Metal", "stage" to "ON_ITS_WAY")
        assertEquals(WishDetails("Heat: Pedal to the Metal", stage = Stage.ON_ITS_WAY), wishes.all().single().details)

        owner.post("/wishes/$id/delete")
        assertEquals(emptyList(), wishes.all())
        assertEquals(404, owner.get("/wishes/$id").status)
    }

    @Test
    @Covers("want-list / Paste an address")
    fun `a campaign brings its own name, picture and end date`() {
        FakeGamefound.campaign("hubworld", "Hubworld: Aidalon", ends = "2027-01-15T20:16:50.36Z")
        val list = ownerBrowser().wish("gamefound" to "$hubworld?ref=mail")
        listOf("Hubworld: Aidalon", "href=\"$hubworld\"", "src=\"https://imgcdn.gamefound.com/projectimage/projects/4607/box.png\"", "by Earthborne Games", "5 days left, until 15 January")
            .forEach { assertContains(list, it) }
        assertEquals(listOf("hubworld"), FakeGamefound.asked)
    }

    @Test
    @Covers("want-list / Ending soon", "want-list / Campaign ended")
    fun `the campaign that ends first is listed first`() {
        FakeGamefound.campaign("late", "Late", ends = "2027-02-01T12:00:00Z")
        FakeGamefound.campaign("soon", "Soon", ends = "2027-01-11T12:00:00Z")
        FakeGamefound.campaign("sooner", "Sooner", ends = "2027-01-11T11:00:00Z")
        FakeGamefound.campaign("over", "Aeon", ends = "2027-01-10T18:00:00Z")
        val owner = ownerBrowser()
        listOf("late", "soon", "sooner", "over").forEach { owner.wish("gamefound" to "gamefound.com/projects/maker/$it") }
        val list = owner.wish("name" to "Azul")

        assertEquals(listOf("Sooner", "Soon", "Late", "Aeon", "Azul"), Regex("<h3>(.*?)</h3>").findAll(list).map { it.groupValues[1] }.toList())
        assertContains(list, "Ends tomorrow")
        assertContains(list, "Campaign ended on 10 January 2027")
        clock.forward(Duration.ofMinutes(4 * 60 + 1)) // Just after midnight in Brussels, and not yet in Greenwich
        assertContains(owner.wantList(), "Ends today")
    }

    @Test
    @Covers("want-list / Gamefound does not know it")
    fun `a campaign without an answer keeps its link`() {
        val list = ownerBrowser().wish("gamefound" to "https://gamefound.com/projects/maker/hubworld-aidalon")
        assertContains(list, "<h3>Hubworld aidalon</h3>")
        assertContains(list, "href=\"https://gamefound.com/projects/maker/hubworld-aidalon\"")
        assertContains(list, "No details yet")
    }

    @Test
    @Covers("want-list / Gamefound is away later")
    fun `running campaigns are asked again, and stay when Gamefound is away`() {
        FakeGamefound.campaign("hubworld", "Hubworld", ends = "2027-01-15T20:00:00Z")
        FakeGamefound.campaign("over", "Over", ends = "2027-01-09T20:00:00Z")
        val owner = ownerBrowser()
        owner.wish("gamefound" to hubworld)
        owner.wish("gamefound" to "https://gamefound.com/projects/maker/over")
        owner.wish("name" to "Not started", "gamefound" to "https://gamefound.com/projects/maker/new")

        FakeGamefound.asked.clear()
        FakeGamefound.isAway = true
        campaigns.refreshRunning()
        assertEquals(setOf("hubworld", "new"), FakeGamefound.asked.toSet())
        assertContains(owner.wantList(), "5 days left, until 15 January")

        FakeGamefound.isAway = false
        FakeGamefound.campaign("hubworld", "Hubworld", ends = "2027-01-20T20:00:00Z")
        FakeGamefound.campaign("new", "New", ends = "2027-02-20T20:00:00Z")
        campaigns.refreshRunning()
        assertContains(owner.wantList(), "10 days left, until 20 January")
        assertFalse("No details yet" in owner.wantList())
    }

    @Test
    fun `an answer that makes no sense does not get in the way`() {
        FakeGamefound.campaign("strange", "Strange", ends = "+999999-01-01T00:00:00Z")
        FakeGamefound.campaigns["rubbish"] = "<html>Be right back</html>"
        val owner = ownerBrowser()
        listOf("strange", "rubbish").forEach { owner.wish("gamefound" to "https://gamefound.com/projects/maker/$it") }
        assertContains(owner.wantList(), "<h3>Rubbish</h3>")
    }

    @Test
    fun `only pictures from Gamefound itself are shown`() {
        FakeGamefound.campaign("hubworld", "Hubworld", ends = "2027-01-15T20:00:00Z", picture = "https://elsewhere.example/box.png")
        val list = ownerBrowser().wish("gamefound" to hubworld)
        assertFalse("elsewhere.example" in list)
        assertContains(ownerBrowser().get("/wishes").getHeader("Content-Security-Policy")!!, "img-src 'self' https://imgcdn.gamefound.com;")
    }

    @Test
    @Covers("want-list / It is here", "want-list / Changed their mind")
    fun `an arrived game moves to the shelf`() {
        val owner = ownerBrowser()
        owner.wish("name" to "Heat", "bgg" to "366013")
        val id = wishes.all().single().id
        assertContains(owner.wantList(), "/games/new?wish=$id")

        val form = owner.get("/games/new?wish=$id").contentAsString
        assertContains(form, "value=\"Heat\"")
        assertContains(form, "value=\"366013\"")
        assertEquals(1, wishes.all().size)

        assertContains(owner.post("/games", "name" to "Heat", "wish" to "$id").contentAsString, "name=\"wish\"")
        assertEquals(1, wishes.all().size)
        owner.post("/games", "name" to "Heat", "bgg" to "366013", "mechanic" to "${mechanic()}", "wish" to "$id")
        assertEquals(listOf("Heat"), games.all().map { it.name })
        assertEquals(emptyList(), wishes.all())
    }

    @Test
    @Covers("want-list / Expansion arrives")
    fun `an arrived expansion joins its game`() {
        val azul = game("Azul")
        val owner = ownerBrowser()
        owner.wish("name" to "Crystal Mosaic", "base" to "$azul")
        val id = wishes.all().single().id
        assertContains(owner.wantList(), "/games/$azul/expansions/new?wish=$id")
        assertContains(owner.get("/games/$azul/expansions/new?wish=$id").contentAsString, "value=\"Crystal Mosaic\"")

        owner.post("/games/$azul/expansions", "name" to "Crystal Mosaic", "wish" to "$id")
        assertEquals(listOf("Crystal Mosaic"), games.expansionsOf(azul).map { it.name })
        assertEquals(emptyList(), wishes.all())
    }

    @Test
    fun `a wish keeps its base game when that is sold`() {
        val azul = game("Azul")
        val owner = ownerBrowser()
        owner.wish("name" to "Crystal Mosaic", "base" to "$azul")
        owner.post("/games/$azul/status", "status" to "SOLD")
        val id = wishes.all().single().id
        assertContains(owner.get("/wishes/$id").contentAsString, Regex("<option[^>]*selected[^>]*>Azul<"))
        owner.post("/wishes/$id", "name" to "Crystal Mosaic", "base" to "$azul", "note" to "Still")
        assertEquals(azul, wishes.all().single().details.baseGameId)
    }

    @Test
    fun `a wish outlives the game that it expands`() {
        val azul = game(GameDetails("Azul"))
        val owner = ownerBrowser()
        owner.wish("name" to "Crystal Mosaic", "base" to "$azul")
        owner.post("/games/$azul/delete")
        assertTrue(games.all().isEmpty())
        owner.wish("name" to "Another", "base" to "$azul")
        assertContains(owner.wantList(), "/games/new?wish=")
    }
}
