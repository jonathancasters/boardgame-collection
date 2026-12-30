package be.jonathancasters.boardgames.people

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class ProfileTest : AppTest() {
    private fun initialsOf(name: String) = Friend(3, name, null).picture.text

    @Test
    @Covers("profiles / First name and surname", "profiles / Only a first name")
    fun `shows the first letters of a name`() {
        assertEquals("JD", initialsOf("Jan De Smet"))
        assertEquals("A", initialsOf("anna"))
        assertEquals(Portrait, owner.picture)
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
