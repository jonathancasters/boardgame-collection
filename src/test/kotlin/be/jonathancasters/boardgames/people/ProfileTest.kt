package be.jonathancasters.boardgames.people

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class ProfileTest : AppTest() {
    private fun initialsOf(name: String) = Friend(3, name, null).initials.text

    @Test
    @Covers("profiles / First name and surname", "profiles / Only a first name")
    fun `shows the first letters of a name`() {
        assertEquals("JD", initialsOf("Jan De Smet"))
        assertEquals("A", initialsOf("anna"))
        assertEquals("D", initialsOf("🎲 (Dice)"))
        assertEquals(null, owner.initials)
    }

    @Test
    @Covers("profiles / Sign out")
    fun `signs out on the own page`() {
        val anna = browserOf(friend("Anna"))
        assertContains(anna.get("/me").contentAsString, "action=\"/logout\"")
        anna.post("/logout")
        assertContains(anna.get("/").redirectedUrl!!, "/invite")
    }

    @Test
    @Covers("profiles / Ratings of a game")
    fun `initials stand next to the name at a rating`() {
        val azul = game()
        browserOf(friend("Anna Peeters")).post("/games/$azul/rating", "score" to "8")
        val opinions = browserOf(friend("Bram")).get("/games/$azul").contentAsString.substringAfter("class=\"opinions\"")
        assertContains(opinions, Regex(">AP</span>\\s*<span><cite>Anna Peeters<"))
    }
}
