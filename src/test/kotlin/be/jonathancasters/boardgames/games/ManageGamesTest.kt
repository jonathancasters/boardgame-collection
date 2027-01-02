package be.jonathancasters.boardgames.games

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What the owner can change. */
class ManageGamesTest : AppTest() {
    private val browser by lazy { ownerBrowser() }

    @Test
    @Covers("game-collection / Add with the minimum")
    fun `a name is enough`() {
        val page = browser.post("/games", "name" to "Azul").redirectedUrl!!
        assertContains(browser.get(page).contentAsString, "Azul")
        assertEquals(Status.OWNED, games.all().single().status)
    }

    @Test
    @Covers("game-collection / Missing name")
    fun `asks for the name`() {
        val response = browser.post("/games", "name" to " ")
        assertEquals(422, response.status)
        assertContains(response.contentAsString, "Fill in a name")
        assertEquals(0, games.all().size)
    }

    @Test
    @Covers("game-collection / Players the wrong way round", "game-collection / Playtime the wrong way round")
    fun `keeps what was typed when something needs a correction`() {
        val page = browser.post(
            "/games", "name" to "Azul", "minPlayers" to "5", "maxPlayers" to "2", "minPlaytime" to "80", "maxPlaytime" to "40",
        ).contentAsString
        assertContains(page, "The first number can’t be higher")
        assertContains(page, "The shortest playtime can’t be longer")
        listOf("Azul", "5", "2", "80", "40").forEach { assertContains(page, "value=\"$it\"") }
        assertEquals(0, games.all().size)
    }

    @Test
    @Covers("game-collection / Same number twice")
    fun `refuses a BoardGameGeek number twice and links to the game that has it`() {
        val azul = game(GameDetails("Azul", bggId = 230802))
        val page = browser.post("/games", "name" to "Azul again", "bgg" to "230802").contentAsString
        assertContains(page, "already have a game with this number")
        assertContains(page, "href=\"/games/$azul\"")

        val root = game("Root")
        browser.post("/games/$root/edit", "name" to "Root", "bgg" to "230802")
        assertNull(games.find(root)!!.details.bggId)
    }

    @Test
    @Covers("game-collection / From and up to", "game-collection / One number")
    fun `the page of a game shows what was filled in`() {
        fun pageOf(name: String, vararg fields: Pair<String, String>): String =
            browser.get(browser.post("/games", "name" to name, *fields).redirectedUrl!!).contentAsString
        val page = pageOf("Everdell", "minPlayers" to "1", "maxPlayers" to "4", "minPlaytime" to "40", "maxPlaytime" to "80", "tags" to "${tag("Family")}")
        browser.post("/games/${games.all().single().id}/expansions", "name" to "Pearlbrook", "minPlaytime" to "60", "maxPlaytime" to "90")
        assertContains(browser.get("/games/${games.all().first { !it.isExpansion }.id}").contentAsString, ">60–90 min</span>")
        listOf("1–4", "40–80 min", "Family").forEach { assertContains(page, "<dd>$it</dd>") }
        assertContains(pageOf("Azul", "minPlaytime" to "45"), "<dd>45 min</dd>")
        assertContains(pageOf("Root", "maxPlaytime" to "1200"), "<dd>1200 min</dd>")
    }

    @Test
    @Covers("game-collection / What was this about?", "game-collection / Describe an expansion", "game-collection / Without a description", "game-collection / Too long")
    fun `a description reminds everyone what a game is about`() {
        val everdell = game("Everdell")
        val anna = browserOf(friend("Anna"))
        assertFalse("class=\"description\"" in anna.get("/games/$everdell").contentAsString)

        browser.post("/games/$everdell/edit", "name" to "Everdell", "description" to "Build a <city> of critters")
        browser.post("/games/$everdell/expansions", "name" to "Pearlbrook", "description" to "Frogs join the city")
        val page = anna.get("/games/$everdell").contentAsString
        assertContains(page.substringBefore("Expansions<"), ">Build a &lt;city&gt; of critters</p>")
        assertContains(page.substringAfter("Expansions<"), ">Frogs join the city</p>")
        assertContains(browser.get("/games/$everdell/edit").contentAsString, "Build a &lt;city&gt; of critters</textarea>")

        val refused = browser.post("/games/$everdell/edit", "name" to "Everdell", "description" to "b".repeat(501)).contentAsString
        assertContains(refused, "Use at most 500 characters")
        assertContains(refused, "b".repeat(501))
        assertEquals("Build a <city> of critters", games.find(everdell)!!.details.description)
    }

    @Test
    @Covers("game-collection / Abstract strategy", "game-collection / Not asked yet", "game-collection / All kinds")
    fun `shows what BoardGameGeek files a game under`() {
        val azul = game("Azul")
        val friend = browserOf(friend())
        assertFalse("mechanism" in friend.get("/games/$azul").contentAsString)

        filed(azul, setOf("Puzzle", "Abstract Strategy"), setOf("Tile Placement", "Open Drafting"))
        val root = game("Root")
        filed(root, setOf("Abstract Strategy"), setOf("Area Majority / Influence"))
        val page = friend.get("/games/$azul").contentAsString
        assertContains(page, Regex("Categories</dt><dd lang=\"en\"><a href=\"/\\?category=Abstract%20Strategy#results\">Abstract Strategy</a>, <a [^>]*>Puzzle</a></dd>"))
        assertContains(page, Regex("<summary>How you play it: 2 mechanisms</summary>\\s*<ul[^>]*><li><a href=\"/\\?mechanism=Open%20Drafting#results\">Open Drafting</a>"))

        val kinds = friend.get("/mechanics").contentAsString
        assertContains(kinds, Regex("<li><a href=\"/\\?category=Abstract%20Strategy#results\">Abstract Strategy <b>2</b></a></li><li><a [^>]*>Puzzle <b>1</b>"))
        assertContains(friend.get("/?mechanism=Area%20Majority%20/%20Influence").contentAsString, "Root")
        filed(game("Brass"), mechanisms = (1..11).map { "Rare $it" }.toSet() + "Open Drafting")
        assertContains(friend.get("/mechanics").contentAsString, Regex("Open Drafting <b>2</b></a></li></ul>\\s*<details>\\s*<summary>And 13 with one game</summary>"))
        browser.post("/games/$root/status", "status" to "SOLD")
        assertFalse("Area Majority" in friend.get("/mechanics").contentAsString)
    }

    @Test
    fun `a game can be changed without retyping it`() {
        val azul = game(GameDetails("Azul", players = 2..4, playtime = 30..45, complexity = "1.76".toBigDecimal(), bggId = 230802, tagIds = setOf(tag("Family"))))
        val form = browser.get("/games/$azul/edit").contentAsString
        listOf("Azul", "2", "4", "30", "45", "1.76", "230802").forEach { assertContains(form, "value=\"$it\"") }
        fun isChosen(id: Long) = Regex("<(?:input|option)[^>]*>").findAll(form).map { it.value }.any { "value=\"$id\"" in it && Regex("checked|selected").containsMatchIn(it) }
        assertTrue(isChosen(tag("Family")))
        assertFalse(isChosen(tag("Party")))

        fun typedIn(form: String, field: String) = Regex("<input[^>]*name=\"$field\"[^>]*>").find(form)!!.value.substringAfter("value=\"", "").substringBefore('"')
        assertEquals(listOf("30", "45"), listOf("minPlaytime", "maxPlaytime").map { typedIn(form, it) })
        browser.post("/games/$azul/edit", "name" to "Azul", "minPlaytime" to "40", "maxPlaytime" to "80")
        assertEquals(40..80, games.find(azul)!!.details.playtime)
        browser.post("/games/$azul/edit", "name" to "Azul", "minPlaytime" to "60")
        assertEquals(60..60, games.find(azul)!!.details.playtime)
        assertEquals(listOf("60", ""), listOf("minPlaytime", "maxPlaytime").map { typedIn(browser.get("/games/$azul/edit").contentAsString, it) }, "one number stays one number")

        browser.post("/games/$azul/edit", "name" to "Azul (mini)", "bgg" to "230802", "tags" to "${tag("Party")}")
        assertEquals(
            GameDetails("Azul (mini)", bggId = 230802, tagIds = setOf(tag("Party"))),
            games.find(azul)!!.details,
        )
    }

    @Test
    @Covers("game-collection / Expansion of an expansion")
    fun `an expansion cannot have expansions`() {
        val everdell = game("Everdell")
        assertContains(browser.get("/games/$everdell/expansions/new").contentAsString, "For Everdell")
        val page = browser.post("/games/$everdell/expansions", "name" to "Pearlbrook").redirectedUrl!!
        val pearlbrook = games.expansionsOf(everdell).single()
        assertEquals("/games/$everdell#expansion-${pearlbrook.id}", browser.get(page).redirectedUrl)

        assertEquals(404, browser.post("/games/${pearlbrook.id}/expansions", "name" to "Too deep").status)
        assertEquals(2, games.all().size)
    }

    @Test
    @Covers("game-collection / Game in use")
    fun `only a game that nothing refers to can be deleted`() {
        val everdell = game(GameDetails("Everdell", tagIds = setOf(tag("Family"))))
        val pearlbrook = expansion(everdell, "Pearlbrook")

        val sellWithExpansions = Regex("<input[^>]*withExpansions[^>]*>").find(browser.get("/games/$everdell/edit").contentAsString)
        assertContains(sellWithExpansions!!.value, "checked")
        val response = browser.post("/games/$everdell/delete")
        assertEquals(409, response.status)
        assertContains(response.contentAsString, "can’t be deleted")
        assertNotNull(games.find(everdell))

        assertEquals("/games/$everdell", browser.post("/games/$pearlbrook/delete").redirectedUrl)
        assertEquals("/", browser.post("/games/$everdell/delete").redirectedUrl)
        assertEquals(0, games.all().size)
    }

    @Test
    @Covers("game-collection / Delete a label in use")
    fun `a label that is used cannot be deleted`() {
        game(GameDetails("Azul", tagIds = setOf(tag("Family"))))
        assertContains(browser.post("/labels/${tag("Family")}/delete").contentAsString, "Games that use it: 1.")
        tag("Family")
    }

    @Test
    @Covers("game-collection / Only one name filled in")
    fun `shows the only name there is, whatever the language`() {
        browser.post("/labels", "english" to "", "dutch" to "Regenachtige dag")
        val rainy = labels.all().last()
        assertContains(browser.get("/games/new").contentAsString, "Regenachtige dag")

        browser.post("/labels/${rainy.id}", "english" to "Rainy day", "dutch" to "Regenachtige dag", "englishExplanation" to "Long and cosy")
        assertContains(browser.get("/mechanics").contentAsString, "Long and cosy")
        assertContains(browser.get("/games/new").contentAsString, "Rainy day")
        browser.post("/labels/${rainy.id}/delete")
        assertFalse("Rainy day" in browser.get("/games/new").contentAsString)
    }

    @Test
    @Covers("game-collection / Good for what", "game-collection / Own words")
    fun `explains the labels, in the words of the owner`() {
        val two = labels.all().single { it.id == tag("Just the two of us") }
        game(GameDetails("Root", tagIds = setOf(two.id)))
        val friend = browserOf(friend())
        assertContains(friend.get("/mechanics").contentAsString, Regex("Really good with two, not just possible.</dd>\\s*<dd><a href=\"/\\?tag=${two.id}#results\">See that game on the shelf"))

        fun save(english: String, dutch: String) =
            browser.post("/labels/${two.id}", "english" to two.names.english!!, "dutch" to two.names.dutch!!, "englishExplanation" to english, "dutchExplanation" to dutch)
        save("", "Gezellig met twee.")
        assertContains(friend.get("/mechanics").contentAsString, "Gezellig met twee.")
        assertContains(save("a".repeat(301), "Blijft staan").contentAsString, Regex("at most 300 characters.*Blijft staan", RegexOption.DOT_MATCHES_ALL))
        save(two.explanation.english!!, two.explanation.dutch!!)
        assertEquals(two, labels.all().single { it.id == two.id })
    }

    @Test
    fun `a label needs a new name`() {
        fun add(english: String) = browser.post("/labels", "english" to english, "dutch" to "").contentAsString
        assertContains(add(" "), "Fill in at least one name")
        assertContains(add("family"), "already in the list")
        assertContains(add("a".repeat(51)), "at most 50 characters")
    }

    @Test
    @Covers("game-collection / Forgot how it goes", "game-collection / In which language")
    fun `shows a rules video and the language of the box`() {
        val azul = game("Azul")
        val friend = browserOf(friend())
        assertContains(browser.get("/games/$azul/edit").contentAsString, "https://www.youtube.com/results?search_query=Azul%20how%20to%20play")
        assertFalse("How do you play this?" in friend.get("/games/$azul").contentAsString || "Language</dt>" in friend.get("/games/$azul").contentAsString)
        assertFalse("name=\"box\"" in friend.get("/").contentAsString)

        browser.post("/games/$azul/edit", "name" to "Azul", "rulesVideo" to "https://youtu.be/a?t=1&b=2", "languages" to "ENGLISH", "languages" to "DUTCH")
        browser.post("/games/$azul/expansions", "name" to "Mosaic", "rulesVideo" to "https://youtu.be/mosaic", "languages" to "ENGLISH")
        game(GameDetails("Root", languages = setOf(BoxLanguage.ENGLISH)))
        val page = friend.get("/games/$azul").contentAsString
        listOf("href=\"https://youtu.be/a?t=1&amp;b=2\"", "href=\"https://youtu.be/mosaic\"", "<dd>Dutch, English</dd>").forEach { assertContains(page, it) }
        val form = browser.get("/games/$azul/edit").contentAsString
        assertContains(form, "value=\"https://youtu.be/a?t=1&amp;b=2\"")
        assertEquals(2, Regex("name=\"languages\"[^>]*checked|checked[^>]*name=\"languages\"").findAll(form).count())
        assertContains(page.substringAfter("<strong>Mosaic"), "English")
        val found = friend.get("/?box=ENGLISH").contentAsString
        assertContains(found, ">2 games found<")
        assertContains(found, Regex("<details open[\\s\\S]*<option[^>]*selected[^>]*>English"))
        assertContains(friend.get("/?box=DUTCH").contentAsString, ">1 game found<")
        games.setStatus(azul, Status.SOLD, withExpansions = false)
        assertFalse(">Dutch<" in friend.get("/").contentAsString)

        val refused = browser.post("/games/$azul/edit", "name" to "Azul", "rulesVideo" to "ask Anna")
        assertEquals(422, refused.status)
        assertContains(refused.contentAsString, "Use a web address")
    }
}
