package be.jonathancasters.boardgames.language

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Browser
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.GameDetails
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LanguageTest : AppTest() {
    private fun phone(language: String) = browser().apply { this.language = language }

    private fun Browser.choose(language: Language, to: String = "/") = post("/language", "language" to language.name, "to" to to)

    @Test
    @Covers("language-choice / English phone", "language-choice / Other language")
    fun `starts in Dutch, unless the phone is in English`() {
        val link = "/i/${tokenOf(friend())}"
        listOf("en-GB,en;q=0.9,nl;q=0.8", "en").forEach { assertContains(phone(it).get(link).contentAsString, "Continue as Anna") }
        listOf("nl-BE,nl;q=0.9,en;q=0.8", "fr-BE,fr;q=0.9,en;q=0.8").forEach { assertContains(phone(it).get(link).contentAsString, "Verder als Anna") }
    }

    @Test
    @Covers("language-choice / Dutch error")
    fun `errors follow the language too`() {
        val page = phone("nl").post("/invite", "link" to "x").contentAsString
        assertContains(page, "<html lang=\"nl\"")
        assertContains(page, "Die link werkt niet")
    }

    @Test
    @Covers("language-choice / Switch on a game page")
    fun `switching stays on the same page`() {
        val azul = game()
        val phone = phone("nl").apply { post("/i/${tokenOf(friend())}") }
        val page = phone.get("/games/$azul").contentAsString
        assertContains(page, "Wat vond je ervan?")
        assertContains(page, "name=\"to\" value=\"/games/$azul\"")
        assertEquals("/games/$azul", phone.choose(Language.ENGLISH, "/games/$azul").redirectedUrl)
        assertContains(phone.get("/games/$azul").contentAsString, "What did you think?")
    }

    @Test
    fun `visitors can switch too, also after a mistake in a form`() {
        val visitor = phone("nl")
        assertContains(visitor.post("/invite", "link" to "x").contentAsString, "name=\"to\" value=\"/invite\"")
        visitor.choose(Language.ENGLISH)
        assertContains(visitor.get("/login").contentAsString, "Owner login")
        assertEquals("/", visitor.choose(Language.DUTCH, "https://evil.example").redirectedUrl)
    }

    @Test
    @Covers("language-choice / Second phone")
    fun `a choice follows a friend to other phones`() {
        val anna = friend()
        val link = "/i/${tokenOf(anna)}"
        val firstPhone = phone("nl").apply { choose(Language.ENGLISH); post(link) }
        assertContains(firstPhone.get("/").contentAsString, "Jonathan’s board games")

        val secondPhone = phone("nl").apply { post(link) }
        assertContains(secondPhone.get("/").contentAsString, "Jonathan’s board games")
        secondPhone.choose(Language.DUTCH)
        assertContains(firstPhone.get("/").contentAsString, "De spellenkast van Jonathan")
    }

    @Test
    fun `the language of the phone is not a choice`() {
        val anna = friend()
        phone("nl").apply { post("/i/${tokenOf(anna)}"); get("/") }
        assertNull(people.find(anna.id)?.language)
    }

    @Test
    @Covers("language-choice / Complexity", "language-choice / Game name")
    fun `numbers follow the language, names stay as they are`() {
        val castles = game(GameDetails("The Castles of Burgundy", complexity = "2.5".toBigDecimal()))
        val phone = phone("nl").apply { post("/i/${tokenOf(friend())}") }
        val dutch = phone.get("/games/$castles").contentAsString
        assertContains(dutch, "2,5 · Gemiddeld")
        assertContains(dutch, "The Castles of Burgundy")
        phone.choose(Language.ENGLISH)
        assertContains(phone.get("/games/$castles").contentAsString, "2.5 · Normal")
    }

    @Test
    fun `the app on the home screen has a name in the language of the phone`() {
        val dutch = phone("nl").get("/app.webmanifest").contentAsString
        assertContains(dutch, "Spellenkast")
        assertContains(dutch, Regex("/icons/icon-round-192-[0-9a-f]{32}\\.png"))
        assertContains(phone("en").get("/app.webmanifest").contentAsString, "Board Games")
    }
}
