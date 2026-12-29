package be.jonathancasters.boardgames.web

import be.jonathancasters.boardgames.AppTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class TextFilesTest {
    private fun texts(file: String) = Properties().apply {
        load(TextFilesTest::class.java.getResourceAsStream("/$file")!!.reader())
    }.entries.associate { "${it.key}" to "${it.value}" }

    private val english = texts("messages.properties")
    private val dutch = texts("messages_nl.properties")

    @Test
    fun `every text exists in both languages`() = assertEquals(english.keys, dutch.keys)

    @Test
    fun `both languages fill in the same details`() {
        val detail = Regex("\\{\\d}")
        fun details(text: String) = detail.findAll(text).map { it.value }.toSet()
        english.forEach { (key, text) -> assertEquals(details(text), details(dutch.getValue(key)), key) }
    }

    @Test
    fun `no text contains a straight apostrophe, which this file format would drop`() {
        (english + dutch).forEach { (key, text) -> assertFalse("'" in text, key) }
    }
}

class LanguageTest : AppTest() {
    private fun invitePage(language: String) = browser().apply { this.language = language }.get("/invite").contentAsString

    @Test
    fun `a Dutch phone gets Dutch`() {
        assertContains(invitePage("nl-BE,nl;q=0.9,en;q=0.8"), "Je hebt een uitnodiging nodig")
        assertContains(invitePage("nl-BE"), "<html lang=\"nl\"")
    }

    @Test
    fun `every other phone gets English`() {
        listOf("en-GB", "fr-BE,fr;q=0.9", "de").forEach { assertContains(invitePage(it), "You need an invite") }
    }

    @Test
    fun `error messages follow the language too`() {
        val response = browser().apply { language = "nl" }.post("/invite", "link" to "x")
        assertContains(response.contentAsString, "Die link werkt niet")
    }
}
