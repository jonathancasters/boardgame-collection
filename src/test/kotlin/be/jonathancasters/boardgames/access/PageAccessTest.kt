package be.jonathancasters.boardgames.access

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Browser
import be.jonathancasters.boardgames.Covers
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PageAccessTest : AppTest() {
    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    lateinit var mappings: RequestMappingHandlerMapping

    private val forEveryone = setOf("GET /login", "POST /login", "GET /invite", "POST /invite", "GET /i/{token}", "POST /i/{token}", "POST /language", "POST /look", "GET /app.webmanifest", "GET /worker.js")
    private val forFriends = setOf("GET /", "GET /games/{id:\\d+}", "GET /g/{code}", "GET /tour", "GET /statistics", "GET /mechanics", "GET /privacy", "POST /tour/done", "GET /plays/{id:\\d+}/photo", "GET /games/{id:\\d+}/cover", "POST /logout", "POST /shelf", "POST /games/{id}/rating", "POST /games/{id}/rating/remove", "POST /games/{id}/interest", "POST /games/{id}/interest/remove", "GET /nights", "GET /nights/{id:\\d+}", "GET /nights/{id}/brought/suggestions", "GET /nights/{id}/games/{game}/cover", "POST /nights/{id}/answer", "POST /nights/{id}/games/{game}/vote", "POST /nights/{id}/brought", "POST /nights/{id}/brought/{game}/remove", "GET /tips", "POST /tips", "POST /tips/{id}/withdraw", "GET /gifts", "POST /gifts/wishes/{id}", "POST /gifts/{id}/leave", "GET /notifications", "POST /notifications", "POST /notifications/topics", "POST /notifications/test", "POST /notifications/off")
    private val forOwner = setOf(
        "GET /games/new", "POST /games", "GET /games/{id}/edit", "POST /games/{id}/edit",
        "GET /games/{id}/expansions/new", "POST /games/{id}/expansions", "POST /games/{id}/status", "POST /games/{id}/delete",
        "GET /translations/{id}", "POST /translations/{id}", "GET /labels", "POST /labels", "POST /labels/{id}", "POST /labels/{id}/delete",
        "GET /games/{id}/plays/new", "POST /games/{id}/plays",
        "GET /plays/new", "POST /plays/new", "GET /journal", "GET /suggestions", "POST /journal/{id}/score",
        "GET /plays/{id}", "POST /plays/{id}", "POST /plays/{id}/delete", "GET /plays/{id}/result", "POST /plays/{id}/result",
        "GET /wishes", "GET /wishes/new", "POST /wishes", "GET /wishes/{id}", "POST /wishes/{id}", "POST /wishes/{id}/stage", "POST /wishes/{id}/favourite", "GET /statistics/collection", "GET /stopwatch", "POST /stopwatch", "POST /stopwatch/stop", "POST /stopwatch/continue", "POST /stopwatch/clear", "POST /wishes/{id}/delete",
        "GET /nights/new", "POST /nights", "GET /nights/{id}/edit", "POST /nights/{id}/edit", "POST /nights/{id}/delete", "POST /nights/{id}/games", "POST /nights/{id}/games/{game}/choose", "POST /nights/{id}/games/{game}/remove",
        "POST /tips/{id}/take", "POST /tips/{id}/dismiss",
        "GET /loans", "GET /games/{id}/loan", "POST /games/{id}/loan", "POST /games/{id}/loan/end",
        "GET /qr-codes", "GET /qr-codes/print",
        "GET /people", "POST /people", "GET /people/{id}", "POST /people/{id}/name", "POST /people/sign-out-everywhere",
        "POST /people/{id}/invite", "POST /people/{id}/invite/remove", "POST /people/{id}/ratings/remove", "POST /people/{id}/forget", "POST /people/{id}/notifications",
    )

    @Test
    fun `somebody decided for every page who may open it`() {
        val pages = mappings.handlerMethods.keys
            .flatMap { page -> page.methodsCondition.methods.flatMap { method -> page.patternValues.map { "$method $it" } } }
        assertEquals(forEveryone + forFriends + forOwner, pages.toSet())
    }

    @Test
    @Covers("access-control / Friend tries an owner page")
    fun `visitors and friends are refused where they should be`() {
        val friend = browserOf(friend())
        (forFriends + forOwner).forEach { page -> assertTrue(browser().open(page).redirectedUrl!!.startsWith("/invite?to="), "visitor on $page") }
        forOwner.forEach { page -> assertEquals(403, friend.open(page).status, "friend on $page") }
        (forFriends - "POST /logout").forEach { page -> assertNotEquals(403, friend.open(page).status, "friend on $page") }
    }

    private fun Browser.open(page: String): MockHttpServletResponse {
        val (method, pattern) = page.split(" ")
        val address = pattern.replace(Regex("\\{[^}]+}"), "0")
        return if (method == "GET") get(address) else post(address)
    }

    @Test
    @Covers("access-control / Visitor opens another page")
    fun `an address that does not exist looks the same to a visitor as one that does`() {
        assertEquals("/invite?to=%2Fpeople", browser().get("/people").redirectedUrl)
        assertEquals("/invite?to=%2Fnothing", browser().get("/nothing").redirectedUrl)

        val invitePage = browser().get("/invite?to=%2Fpeople").contentAsString
        assertContains(invitePage, "You need an invite")
        assertContains(invitePage, "name=\"link\"")
        assertFalse("Jonathan" in invitePage)
    }

    @Test
    fun `a part of a page that needs signing in again loads the whole invite page`() {
        val response = browser().send(MockMvcRequestBuilders.get("/people").header("HX-Request", "true"))
        assertEquals("/invite?to=%2Fpeople", response.getHeader("HX-Redirect"))
        val suggestions = browser().send(MockMvcRequestBuilders.get("/nights/1/brought/suggestions").header("HX-Request", "true").header("HX-Current-URL", "https://games.example.com/nights/1?answered"))
        assertEquals("/invite?to=%2Fnights%2F1%3Fanswered", suggestions.getHeader("HX-Redirect"))
    }

    @Test
    fun `styles, icons and the health check are open`() {
        listOf("/css/app.css", "/js/app.js", "/fonts/nunito.woff2", "/img/game-night.svg", "/icons/icon-192.png", "/icons/icon-round-192.png", "/app.webmanifest").forEach {
            assertEquals(200, browser().get(it).status, it)
        }
        val health = browser().get("/actuator/health")
        assertEquals(200, health.status)
        assertFalse("PostgreSQL" in health.contentAsString)
    }

    @Test
    fun `pages tell other websites nothing and cannot be shown inside them`() {
        val page = browser().get("/invite")
        assertEquals("no-referrer", page.getHeader("Referrer-Policy"))
        assertContains(page.getHeader("Content-Security-Policy")!!, "frame-ancestors 'none'")
        assertTrue("no-store" in page.getHeader("Cache-Control")!!)
    }
}
