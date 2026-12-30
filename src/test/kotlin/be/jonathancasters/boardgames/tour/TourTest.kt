package be.jonathancasters.boardgames.tour

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Browser
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.ratings.Ratings
import org.springframework.beans.factory.annotation.Autowired
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class TourTest : AppTest() {
    @Autowired
    lateinit var ratings: Ratings

    private fun Browser.isInvited() = "Nice to see you, Anna" in get("/").contentAsString

    @Test
    @Covers("guided-tour / First visit", "guided-tour / No thanks", "guided-tour / Later")
    fun `invites a friend until they answer, on all their devices`() {
        game("Azul")
        val anna = friend("Anna")
        val (phone, tablet) = browserOf(anna) to browserOf(anna)
        assertEquals(true, phone.isInvited())
        assertContains(phone.get("/").contentAsString, "Azul")

        phone.post("/tour/done")
        assertEquals(false, tablet.isInvited())
        assertContains(phone.get("/").contentAsString, "href=\"/tour\"")
        assertEquals(200, phone.get("/tour").status)
        assertEquals(false, phone.isInvited())
        assertFalse("Nice to see you" in ownerBrowser().get("/").contentAsString)
    }

    @Test
    @Covers("guided-tour / Try a score")
    fun `a score in the tour goes nowhere`() {
        val tour = browserOf(friend()).get("/tour").contentAsString
        assertContains(tour, "When are we playing again?")
        assertFalse(Regex("<form(?:(?!</form>).)*name=\"try\"", RegexOption.DOT_MATCHES_ALL).containsMatchIn(tour))
        assertEquals(emptyMap(), ratings.perGame())
    }
}
