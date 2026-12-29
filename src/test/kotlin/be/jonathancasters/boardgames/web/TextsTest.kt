package be.jonathancasters.boardgames.web

import java.util.Properties
import kotlin.test.Test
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
