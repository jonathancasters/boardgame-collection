package be.jonathancasters.boardgames.access

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PageAccessTest : AppTest() {
    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    lateinit var mappings: RequestMappingHandlerMapping

    private enum class Access { EVERYONE, SIGNED_IN, OWNER }

    /** A new page makes the first test fail until someone decides here who may open it. */
    private val expected = mapOf(
        "/error" to Access.EVERYONE,
        "/login" to Access.EVERYONE,
        "/invite" to Access.EVERYONE,
        "/i/{token}" to Access.EVERYONE,
        "/" to Access.SIGNED_IN,
        "/logout" to Access.SIGNED_IN,
        "/people" to Access.OWNER,
        "/people/{id}" to Access.OWNER,
        "/people/{id}/name" to Access.OWNER,
        "/people/{id}/invite" to Access.OWNER,
        "/people/{id}/invite/remove" to Access.OWNER,
    )

    @Test
    fun `somebody decided for every page who may open it`() {
        val pages = mappings.handlerMethods.keys.flatMap { it.patternValues }.toSet()
        assertEquals(expected.keys, pages)
    }

    @Test
    @Covers("access-control / Friend tries an owner page")
    fun `visitors and friends are refused where they should be`() {
        val friend = browserOf(friend())
        // Everything is sent as a form with a wrong person number, so nothing changes when it is let through
        expected.forEach { (page, access) ->
            val address = page.replace(Regex("\\{\\w+}"), "0")
            val asVisitor = browser().post(address)
            val visitorRefused = asVisitor.redirectedUrl?.startsWith("/invite?to=") == true
            assertEquals(access != Access.EVERYONE, visitorRefused, "visitor on $page")
            if (page != "/logout") {
                assertEquals(access == Access.OWNER, friend.post(address).status == 403, "friend on $page")
            }
        }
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
    }

    @Test
    fun `styles, icons and the health check are open`() {
        listOf("/css/app.css", "/js/app.js", "/fonts/nunito.woff2", "/img/game-night.svg", "/icons/icon-192.png", "/icons/app.webmanifest").forEach {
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
