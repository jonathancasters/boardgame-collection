package be.jonathancasters.boardgames.access

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InviteLinkTest : AppTest() {

    @Test
    @Covers("access-control / First use")
    fun `a friend opens the link, confirms and is recognised by name`() {
        val browser = browser()
        val link = "/i/${tokenOf(friend())}"
        assertContains(browser.get(link).contentAsString, "Continue as Anna")
        assertEquals("/", browser.post(link).redirectedUrl)
        assertContains(browser.get("/").contentAsString, "Signed in as Anna")
    }

    @Test
    @Covers("access-control / Another device")
    fun `the same link works on a second device`() {
        val anna = friend()
        val phones = listOf(browserOf(anna), browserOf(anna))
        phones.forEach { assertContains(it.get("/").contentAsString, "Signed in as Anna") }
    }

    @Test
    @Covers("access-control / Link opened inside a chat app")
    fun `a link opened in a chat app still works in the normal browser`() {
        val link = "/i/${tokenOf(friend())}"
        browser().get(link)
        val normalBrowser = browser()
        normalBrowser.get(link)
        normalBrowser.post(link)
        assertContains(normalBrowser.get("/").contentAsString, "Signed in as Anna")
    }

    @Test
    @Covers("access-control / Link preview")
    fun `a link preview signs nobody in and does not give away the name`() {
        val anna = friend()
        val chatApp = browser()
        val page = chatApp.get("/i/${tokenOf(anna)}").contentAsString

        assertNull(invites.of(anna.id)!!.lastUsedAt)
        assertEquals(302, chatApp.get("/").status)
        assertFalse("Anna" in page.substringBefore("</head>"))
    }

    @Test
    @Covers("access-control / Owner checks a link")
    fun `opening someone else's link changes nothing until confirmed`() {
        val anna = friend()
        val browser = ownerBrowser()
        val page = browser.get("/i/${tokenOf(anna)}").contentAsString
        assertContains(page, "signed in as Jonathan")
        assertContains(page, "switch to Anna")
        assertContains(browser.get("/").contentAsString, "Signed in as Jonathan")

        browser.post("/i/${tokenOf(anna)}")
        assertContains(browser.get("/").contentAsString, "Signed in as Anna")
        assertEquals(403, browser.get("/people").status)
    }

    @Test
    @Covers("access-control / Other browser")
    fun `pasting the link leads to the page the friend first tried to open`() {
        val anna = friend()
        val browser = browser()
        val invitePage = browser.get("/somewhere?a=1&b=2").redirectedUrl!!
        assertContains(browser.get(invitePage).contentAsString, "value=\"/somewhere?a=1&amp;b=2\"")

        val response = browser.post("/invite", "link" to "https://games.example.com/i/${tokenOf(anna)}", "to" to "/somewhere?a=1&b=2")
        assertEquals("/somewhere?a=1&b=2", response.redirectedUrl)
        assertContains(browser.get("/").contentAsString, "Signed in as Anna")
    }

    @Test
    fun `pasting something else explains what to do`() {
        val response = browser().post("/invite", "link" to "hello", "to" to "/")
        assertEquals(404, response.status)
        assertContains(response.contentAsString, "That link doesn’t work")
    }

    @Test
    @Covers("access-control / Return visit")
    fun `a friend who visits in month 11 and month 20 is still signed in`() {
        val browser = browserOf(friend())
        clock.forward(Duration.ofDays(335))
        val visit = browser.get("/")
        assertEquals(200, visit.status)
        val renewed = assertNotNull(visit.getCookie(DEVICE_COOKIE), "the browser must also keep the cookie longer")
        assertEquals(Duration.ofDays(365).seconds.toInt(), renewed.maxAge)

        clock.forward(Duration.ofDays(270))
        assertEquals(200, browser.get("/").status)
        clock.forward(Duration.ofDays(366))
        assertEquals(302, browser.get("/").status)
    }

    @Test
    fun `an address with curly brackets survives signing in`() {
        val response = browser().post("/invite", "link" to tokenOf(friend()), "to" to "/a?b={c}")
        assertEquals("/a?b={c}", response.redirectedUrl)
    }

    @Test
    fun `the cookie cannot be read by scripts or sent without HTTPS`() {
        val cookie = browser().post("/i/${tokenOf(friend())}").getCookie(DEVICE_COOKIE)!!
        assertTrue(cookie.isHttpOnly)
        assertTrue(cookie.secure)
    }

    @Test
    fun `an invented link is refused`() {
        assertEquals(404, browser().get("/i/${newToken()}").status)
        assertEquals(404, browser().post("/i/${newToken()}").status)
    }
}
