package be.jonathancasters.boardgames.web

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Browser
import be.jonathancasters.boardgames.Covers
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class LookTest : AppTest() {
    private fun Browser.look(path: String = "/invite") = Regex("<html[^>]*data-look=\"([a-z]+)\"").find(get(path).contentAsString)?.groupValues?.get(1)

    @Test
    @Covers("appearance / Dark phone", "appearance / Dark by choice")
    fun `follows the device until someone chooses, and remembers that on the device`() {
        val azul = game()
        val laptop = browserOf(friend())
        assertEquals(null, laptop.look("/games/$azul"))

        val response = laptop.post("/look", "look" to "DARK", "to" to "/games/$azul")
        assertEquals("/games/$azul", response.redirectedUrl)
        assertContains(response.getHeader("Set-Cookie")!!, "Max-Age=31536000")
        assertEquals(listOf<String?>("dark", "dark"), listOf(laptop.look("/games/$azul"), laptop.look("/")))
        assertEquals(null, browser().look())

        laptop.post("/look", "look" to "LIGHT")
        assertEquals("light", laptop.look("/"))
    }
}
