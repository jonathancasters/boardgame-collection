package be.jonathancasters.boardgames.games

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Browser
import be.jonathancasters.boardgames.Covers
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What the owner and friends see on the shelf. */
class CollectionTest : AppTest() {
    private val friend by lazy { browserOf(friend()) }
    private val ownerBrowser by lazy { ownerBrowser() }

    private fun Browser.shelf(filters: String = ""): List<String> =
        Regex("<strong>([^<]+)</strong>").findAll(get("/$filters").contentAsString).map { it.groupValues[1] }.toList()

    @Test
    @Covers("game-collection / Expansion in totals")
    fun `expansions do not count as games`() {
        val everdell = game("Everdell")
        expansion(everdell, "Pearlbrook")
        expansion(everdell, "Spirecrest")
        assertContains(friend.get("/").contentAsString, ">1 game<")
        assertEquals(listOf("Everdell"), friend.shelf())
        assertContains(friend.get("/games/$everdell").contentAsString, "Pearlbrook")
    }

    @Test
    @Covers("game-collection / Combine filters")
    fun `filters work together and the list is sorted by name`() {
        game(GameDetails("everdell", players = 1..4, complexity = "2.82".toBigDecimal()))
        game(GameDetails("Dominion", players = 2..4, complexity = "2.35".toBigDecimal()))
        game(GameDetails("Azul", players = 2..4, complexity = "1.76".toBigDecimal()))
        game(GameDetails("Patchwork", players = 2..2, complexity = "2.1".toBigDecimal()))
        assertEquals(listOf("Dominion", "everdell"), friend.shelf("?players=4&complexity=NORMAL"))
    }

    @Test
    @Covers("game-collection / Only an hour left")
    fun `filters on the most time there is`() {
        listOf("Azul" to 30..45, "Root" to 60..90, "Dominion" to 30..30, "Coup" to null, "Everdell" to 40..60).forEach { (name, minutes) -> game(GameDetails(name, playtime = minutes)) }
        assertEquals(listOf("Azul", "Dominion", "Everdell"), friend.shelf("?minutes=60"))
        assertContains(friend.get("/?minutes=60").contentAsString, Regex("<details open.*>[\\s\\S]*<option[^>]*selected[^>]*>Up to 60 min"))
        assertEquals(5, friend.shelf("?minutes=").size)
    }

    @Test
    @Covers("game-collection / Open the shelf")
    fun `divides the shelf from easy to extreme`() {
        listOf("Root" to "3.8", "Azul" to "1.7", "Voyages" to "4.01", "Citadels" to "2", "Carcassonne" to "1.9").forEach { (name, complexity) -> game(GameDetails(name, complexity = complexity.toBigDecimal())) }
        game("Skull King")
        fun parts(browser: Browser, order: String = "") = Regex("<h2 class=\"shelf-name\">([^<]+)|<strong>([^<]+)").findAll(browser.get("/$order").contentAsString)
            .map { it.groupValues.drop(1).joinToString("") }.toList()
        assertEquals(listOf("Easy", "Azul", "Carcassonne", "Normal", "Citadels", "Challenging", "Root", "Hard", "Voyages", "Complexity unknown", "Skull King"), parts(friend))
        assertEquals(listOf("Azul", "Carcassonne", "Citadels", "Root", "Skull King", "Voyages"), parts(friend, "?sort=NAME"))
    }

    @Test
    @Covers("game-collection / Most played")
    fun `sorts by number of plays`() {
        val (azul, root) = game("Azul") to game("Root")
        game("Catan")
        ownerBrowser.post("/games/$azul/plays", "date" to "2027-01-05")
        ownerBrowser.post("/games/$root/plays", "date" to "2027-01-05", "times" to "3")
        assertEquals(listOf("Root", "Azul", "Catan"), friend.shelf("?sort=PLAYS"))
    }

    @Test
    @Covers("game-collection / At a glance")
    fun `shows five facts with each game`() {
        val azul = game(GameDetails("Azul", players = 2..4, complexity = "1.76".toBigDecimal()))
        ownerBrowser.post("/games/$azul/rating", "score" to "9")
        friend.post("/games/$azul/rating", "score" to "7")
        ownerBrowser.post("/games/$azul/plays", "date" to "2027-01-05", "times" to "3")
        val page = friend.get("/").contentAsString
        val legend = page.substringAfter("<dl class=\"legend\">")
        listOf("Rating by Jonathan", "Rating by friends").forEach { assertContains(legend, it) }
        val facts = page.substringAfter("class=\"facts\"").substringBefore("</a>")
        listOf("Jonathan 9", "Friends 7.0", "2–4", ">Easy<", "Played 3×").forEach { assertContains(facts, it) }
    }

    @Test
    @Covers("game-collection / Short list", "game-collection / Next time")
    fun `the shelf can be a short list`() {
        val azul = game(GameDetails("Azul", players = 2..4, complexity = "1.8".toBigDecimal()))
        game(GameDetails("Coup", players = 2..3))
        ownerBrowser.post("/games/$azul/rating", "score" to "9")
        val anna = friend("Anna")
        val phone = browserOf(anna)
        fun listOn(browser: Browser, filters: String = "") = browser.get("/$filters").contentAsString.substringAfter("class=\"names\"", "").substringBefore("</ul>")
        assertEquals("", listOn(phone))

        assertEquals("/?players=4", phone.post("/shelf", "view" to "LIST", "to" to "/?players=4").redirectedUrl)
        val list = listOn(phone, "?players=4")
        listOf("Azul</strong>", "2–4", "Easy", "<b>9</b>").forEach { assertContains(list, it) }
        assertFalse("Coup" in list || "<img" in list || "class=\"box" in phone.get("/").contentAsString)
        assertContains(phone.get("/").contentAsString, Regex("aria-pressed=\"true\"[^>]*value=\"LIST\"|value=\"LIST\"[^>]*aria-pressed=\"true\""))
        assertEquals("", listOn(browserOf(anna)), "another device")
        phone.post("/shelf", "view" to "BOXES")
        assertEquals("", listOn(phone))
    }

    @Test
    @Covers("game-collection / Filter on a mechanism", "game-collection / What does it mean")
    fun `filters on what BoardGameGeek calls it`() {
        filed(game("Pandemic"), setOf("Medical"), setOf("Cooperative Game", "Hand Management"))
        filed(game("Azul"), setOf("Abstract Strategy"), setOf("Open Drafting"))
        assertEquals(listOf("Pandemic"), friend.shelf("?mechanism=Cooperative%20Game"))
        assertEquals(listOf("Pandemic"), friend.shelf("?category=Medical&mechanism=Hand%20Management"))
        assertEquals(emptyList(), friend.shelf("?category=Medical&mechanism=Open%20Drafting"))
        assertEquals(2, friend.shelf("?category=&mechanism=").size)

        db.sql("insert into bgg_terms (kind, name, bgg_id) values ('MECHANISM', 'Open Drafting', 2041) on conflict do nothing").update()
        listOf("/?category=Nope", "/?mechanism=%00").forEach { assertEquals(200, friend.get(it).status) }
        assertContains(friend.get("/?category=Nope").contentAsString, Regex("<option[^>]* selected=[^>]*>Nope"))
        assertContains(friend.get("/?mechanism=Open%20Drafting").contentAsString, Regex("href=\"https://boardgamegeek.com/boardgamemechanic/2041\"[^>]*>What does “Open Drafting” mean"))
    }

    @Test
    @Covers("game-collection / Search for an expansion")
    fun `searching for an expansion finds its base game`() {
        expansion(game("Everdell"), "Pearlbrook")
        game("Azul")
        assertEquals(listOf("Everdell"), friend.shelf("?q=pearl"))
        assertEquals(listOf("Azul"), friend.shelf("?q=AZU"))

        game("Orléans")
        assertEquals(listOf("Orléans"), friend.shelf("?q=orleans"))
    }

    @Test
    @Covers("game-collection / Several tags")
    fun `a game needs all the chosen tags`() {
        val (family, party) = tag("Family") to tag("Party")
        game(GameDetails("Codenames", tagIds = setOf(family, party)))
        game(GameDetails("Azul", tagIds = setOf(family)))
        assertEquals(listOf("Codenames"), friend.shelf("?tag=$family&tag=$party"))
    }

    @Test
    @Covers("game-collection / Unknown value")
    fun `a game without a player count is not found by player count`() {
        game("Skull King")
        assertEquals(emptyList(), friend.shelf("?players=4"))
    }

    @Test
    @Covers("game-collection / Nothing found")
    fun `says when nothing matches`() {
        game()
        val page = friend.get("/?q=zzz").contentAsString
        assertContains(page, "No game matches")
        assertContains(page, "Clear the filters")
    }

    @Test
    @Covers("game-collection / For sale")
    fun `friends do not learn that a game is for sale`() {
        val azul = game("Azul")
        ownerBrowser.post("/games/$azul/status", "status" to "FOR_SALE")
        listOf("/", "/games/$azul", "/?status=FOR_SALE").forEach { assertFalse("or sale" in friend.get(it).contentAsString, it) }
        assertEquals(listOf("Azul"), friend.shelf())
        assertContains(ownerBrowser.get("/games/$azul").contentAsString, "For sale")
        assertEquals(listOf("Azul"), ownerBrowser.shelf("?status=FOR_SALE"))
    }

    @Test
    @Covers("game-collection / Sell a game", "game-collection / Sold")
    fun `a sold game leaves the shelf, but not the owner's history`() {
        val everdell = game("Everdell")
        expansion(everdell, "Pearlbrook")
        ownerBrowser.post("/games/$everdell/status", "status" to "SOLD", "withExpansions" to "true")

        assertEquals(emptyList(), ownerBrowser.shelf())
        assertEquals(listOf("Everdell"), ownerBrowser.shelf("?status=SOLD"))
        assertEquals(setOf(Status.SOLD), games.all().map { it.status }.toSet())

        assertEquals(emptyList(), friend.shelf("?status=SOLD"))
        val page = friend.get("/games/$everdell")
        assertContains(page.contentAsString, "no longer in the collection")
        assertFalse("Everdell" in page.contentAsString)
    }

    @Test
    fun `an expansion can stay when its base game is sold, or leave on its own`() {
        val everdell = game("Everdell")
        val pearlbrook = expansion(everdell, "Pearlbrook")
        ownerBrowser.post("/games/$everdell/status", "status" to "SOLD")
        assertEquals(Status.OWNED, games.find(pearlbrook)!!.status)
        assertEquals(listOf("Everdell"), ownerBrowser.shelf("?status=OWNED"))

        ownerBrowser.post("/games/$everdell/status", "status" to "OWNED")
        ownerBrowser.post("/games/$pearlbrook/status", "status" to "SOLD")
        assertFalse("Pearlbrook" in friend.get("/games/$everdell").contentAsString)
        assertEquals(emptyList(), friend.shelf("?q=pearl"))
        assertEquals(410, friend.get("/games/$pearlbrook").status)
        assertEquals(listOf("Everdell"), ownerBrowser.shelf("?status=SOLD"))
    }

    @Test
    fun `friends see no buttons that only work for the owner`() {
        val azul = game()
        val pages = listOf("/", "/games/$azul")
        fun links(browser: Browser) = pages.flatMap { Regex("(?:href|action)=\"([^\"]+)\"").findAll(browser.get(it).contentAsString).map { link -> link.groupValues[1] } }
        val ownerOnly = Regex("/games/new|/edit|/expansions/new|/plays|/people|/labels|/qr-codes")
        assertEquals(emptyList(), links(friend).filter(ownerOnly::containsMatchIn))
        assertTrue(links(ownerBrowser).any(ownerOnly::containsMatchIn))
    }

    @Test
    @Covers("game-collection / Game with a number")
    fun `links to BoardGameGeek when the number is known`() {
        val azul = game(GameDetails("Azul", bggId = 230802))
        assertContains(friend.get("/games/$azul").contentAsString, "https://boardgamegeek.com/boardgame/230802")
        assertFalse("boardgamegeek.com/boardgame" in friend.get("/games/${game("Root")}").contentAsString)
    }

    @Test
    @Covers("game-collection / No complexity known")
    fun `shows the complexity with its band, or that it is unknown`() {
        val everdell = game(GameDetails("Everdell", complexity = "3.0".toBigDecimal()))
        assertContains(friend.get("/games/$everdell").contentAsString, "3.0 · Normal")
        assertContains(friend.get("/games/${game()}").contentAsString, "Unknown")
    }
}
