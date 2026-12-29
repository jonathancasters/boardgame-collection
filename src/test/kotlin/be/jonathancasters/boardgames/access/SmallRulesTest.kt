package be.jonathancasters.boardgames.access

import be.jonathancasters.boardgames.TestClock
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LoginLimiterTest {
    private val clock = TestClock()
    private val limiter = LoginLimiter(clock)

    @Test
    fun `refuses a visitor for 15 minutes after five wrong passwords`() {
        repeat(4) { limiter.wrongPassword("bot") }
        assertFalse(limiter.isRefused("bot"))
        limiter.wrongPassword("bot")
        assertTrue(limiter.isRefused("bot"))
        assertFalse(limiter.isRefused("someone else"))

        clock.forward(Duration.ofMinutes(14))
        assertTrue(limiter.isRefused("bot"))
        clock.forward(Duration.ofMinutes(1))
        assertFalse(limiter.isRefused("bot"))
    }

    @Test
    fun `forgets wrong passwords from more than 15 minutes ago`() {
        repeat(4) { limiter.wrongPassword("owner") }
        clock.forward(Duration.ofMinutes(16))
        limiter.wrongPassword("owner")
        assertFalse(limiter.isRefused("owner"))
    }

    @Test
    fun `needs five new wrong passwords after the wait`() {
        repeat(5) { limiter.wrongPassword("bot") }
        clock.forward(Duration.ofMinutes(15))
        repeat(4) { limiter.wrongPassword("bot") }
        assertFalse(limiter.isRefused("bot"))
    }

    @Test
    fun `keeps no list of visitors from long ago`() {
        repeat(5) { limiter.wrongPassword("refused") }
        limiter.wrongPassword("one mistake")
        clock.forward(Duration.ofMinutes(14))
        limiter.wrongPassword("someone new")
        assertEquals(3, limiter.rememberedVisitors)
        clock.forward(Duration.ofMinutes(1))
        limiter.wrongPassword("someone new")
        assertEquals(1, limiter.rememberedVisitors)
    }

    @Test
    fun `starts again after the right password`() {
        repeat(4) { limiter.wrongPassword("owner") }
        limiter.signedIn("owner")
        repeat(4) { limiter.wrongPassword("owner") }
        assertFalse(limiter.isRefused("owner"))
    }
}

class TokensTest {
    private val token = newToken()

    @Test
    fun `makes a different token of 256 bits each time`() {
        assertEquals(43, token.length)
        assertNotEquals(token, newToken())
    }

    @Test
    fun `finds the token in what people paste`() {
        assertEquals(token, tokenFromPastedText("https://games.example.com/i/$token"))
        assertEquals(token, tokenFromPastedText("  Hey Anna! https://games.example.com/i/$token\nSee you!"))
        assertEquals(token, tokenFromPastedText(" $token "))
    }

    @Test
    fun `refuses half a link`() {
        assertNull(tokenFromPastedText("https://games.example.com/i/${token.dropLast(1)}"))
        assertNull(tokenFromPastedText("https://games.example.com/i/${token}x"))
        assertNull(tokenFromPastedText("hello"))
    }
}

class ReturnAddressTest {
    @Test
    fun `keeps addresses inside the app`() {
        assertEquals("/games/3?sort=name", safeReturnAddress("/games/3?sort=name"))
    }

    @Test
    fun `replaces everything else by the start page`() {
        listOf(null, "", "https://evil.example", "//evil.example", "/\\evil.example", "/a\r\nb", "games", "/" + "a".repeat(600))
            .forEach { assertEquals("/", safeReturnAddress(it), "for $it") }
    }
}

class VisitorsTest {
    @Test
    fun `believes the Cloudflare address only behind the tunnel`() {
        assertEquals("203.0.113.7", visitorKey("172.18.0.2", "203.0.113.7", behindTunnel = true))
        assertEquals("172.18.0.2", visitorKey("172.18.0.2", "203.0.113.7", behindTunnel = false))
        assertEquals("172.18.0.2", visitorKey("172.18.0.2", "not an address", behindTunnel = true))
    }

    @Test
    fun `counts one IPv6 network as one visitor`() {
        assertEquals(
            visitorKey("::1", "2001:db8:1:2::1", behindTunnel = true),
            visitorKey("::1", "2001:db8:1:2:ffff::9", behindTunnel = true),
        )
        assertNotEquals(
            visitorKey("::1", "2001:db8:1:2::1", behindTunnel = true),
            visitorKey("::1", "2001:db8:1:3::1", behindTunnel = true),
        )
    }
}
