package be.jonathancasters.boardgames.web

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse

class PrivacyTest : AppTest() {
    @Test
    @Covers("privacy / Friend is curious", "privacy / Stranger")
    fun `friends read on every page what is kept about them`() {
        val friend = browserOf(friend())
        listOf("/", "/games/${game()}", "/privacy").forEach { page ->
            val text = friend.get(page).contentAsString
            assertContains(text, "href=\"/privacy\"")
            listOf("What you think of games", "When you played along", "how many days a month you drop by", "We compare scores", "DeepL", "Only I see the rest, except which gift", "Send me a message.", "– Jonathan").forEach { assertContains(text, it) }
        }
        val stranger = browser().get("/invite").contentAsString
        assertFalse("/privacy" in stranger || "Jonathan" in stranger)
    }
}
