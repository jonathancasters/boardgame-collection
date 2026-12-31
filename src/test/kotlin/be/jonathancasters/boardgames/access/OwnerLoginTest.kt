package be.jonathancasters.boardgames.access

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.Browser
import be.jonathancasters.boardgames.OWNER_PASSWORD
import be.jonathancasters.boardgames.OWNER_USERNAME
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class OwnerLoginTest : AppTest() {
    @Autowired
    lateinit var ownerPassword: OwnerPassword

    /** The app remembers wrong passwords longer than one test. */
    @BeforeEach
    fun forgetWrongPasswords() = listOf("203.0.113.7", "198.51.100.1").forEach { visitor ->
        clock.forward(Duration.ofMinutes(15))
        browser().apply { address = visitor }.login()
        db.sql("delete from sessions").update()
    }

    private fun Browser.login(password: String = OWNER_PASSWORD, to: String = "/people"): MockHttpServletResponse =
        post("/login", "username" to OWNER_USERNAME, "password" to password, "to" to to)

    @Test
    @Covers("access-control / Correct login")
    fun `the right password leads to the page the owner first tried to open`() {
        val browser = browser()
        val invitePage = browser.get(browser.get("/people").redirectedUrl!!).contentAsString
        val loginPage = browser.get(linkIn(invitePage, "/login")).contentAsString
        val address = Regex("name=\"to\"[^>]*value=\"([^\"]+)\"").find(loginPage.substringAfter("<main"))!!.groupValues[1]
        assertEquals("/people", browser.login(to = address).redirectedUrl)
        assertEquals(200, browser.get("/people").status)
        assertContains(linkIn(loginPage, "/invite"), "to=/people")
    }

    private fun linkIn(page: String, start: String) = Regex("href=\"($start[^\"]*)\"").find(page)!!.groupValues[1]

    @Test
    fun `never sends the owner to another website`() {
        assertEquals("/", browser().login(to = "https://evil.example").redirectedUrl)
    }

    @Test
    fun `a wrong password does not sign in`() {
        val browser = browser()
        val response = browser.login(password = "something else entirely")
        assertEquals(401, response.status)
        assertContains(response.contentAsString, "isn’t right")
        assertEquals(302, browser.get("/people").status)
    }

    @Test
    @Covers("access-control / Attacker guesses")
    fun `five wrong passwords stop only that visitor`() {
        val bot = browser().apply { address = "198.51.100.1" }
        val signedInBefore = ownerBrowser()
        repeat(5) { bot.login(password = "guess number $it") }

        assertEquals(429, bot.login().status)
        assertEquals("/people", browser().login().redirectedUrl)
        assertEquals(200, signedInBefore.get("/people").status)

        clock.forward(Duration.ofMinutes(15))
        assertEquals("/people", bot.login().redirectedUrl)
    }

    @Test
    fun `the owner stays signed in for 90 days after the last visit`() {
        val browser = ownerBrowser()
        clock.forward(Duration.ofDays(89))
        assertEquals(200, browser.get("/people").status)
        clock.forward(Duration.ofDays(89))
        assertEquals(200, browser.get("/people").status)
        clock.forward(Duration.ofDays(90))
        assertEquals(302, browser.get("/people").status)
    }

    @Test
    fun `the right password clears earlier mistakes`() {
        repeat(2) {
            repeat(4) { browser().login(password = "a typing mistake") }
            assertEquals("/people", browser().login().redirectedUrl)
        }
    }

    @Test
    fun `signing in again replaces the session on that device`() {
        ownerBrowser().login()
        assertEquals(1, db.sql("select count(*) from sessions").query(Int::class.java).single())
    }

    @Test
    fun `signing out ends the session itself, not only the cookie`() {
        val browser = ownerBrowser()
        browser.post("/logout")
        assertEquals(302, browser.get("/").status)
        assertEquals(0, db.sql("select count(*) from sessions").query(Int::class.java).single())
    }

    @Test
    @Covers("access-control / Lost phone")
    fun `signing out everywhere ends every device of the owner`() {
        val (lost, laptop) = ownerBrowser() to ownerBrowser()
        val anna = browserOf(friend("Anna"))
        assertEquals("/login", laptop.post("/people/sign-out-everywhere").redirectedUrl)
        assertEquals(listOf(302, 302, 200), listOf(lost, laptop, anna).map { it.get("/").status })
    }

    @Test
    @Covers("access-control / New password")
    fun `a new password signs the owner out everywhere`() {
        val (phone, anna) = ownerBrowser() to browserOf(friend("Anna"))
        ownerPassword.compareWithLastTime(OWNER_PASSWORD)
        assertEquals(200, phone.get("/").status, "a restart changes nothing")
        try {
            ownerPassword.compareWithLastTime("another ${"very ".repeat(20)}long password")
            assertEquals(listOf(302, 200), listOf(phone, anna).map { it.get("/").status })
        } finally {
            ownerPassword.compareWithLastTime(OWNER_PASSWORD)
        }
    }

    @Test
    fun `only the owner can send a file`() {
        fun upload() = MockMvcRequestBuilders.post("/login").contentType(MediaType.MULTIPART_FORM_DATA).content("--x")
        listOf(browser(), browserOf(friend())).forEach { assertEquals(403 to null, it.send(upload()).run { status to redirectedUrl }) }
    }

    @Test
    fun `refuses a form that comes from another website`() {
        val request = MockMvcRequestBuilders.post("/login").param("username", OWNER_USERNAME).param("password", OWNER_PASSWORD)
        assertEquals(403, browser().send(request).status)
    }
}
