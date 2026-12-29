package be.jonathancasters.boardgames.access

import java.time.Clock
import java.time.Duration
import java.time.Instant

/** Refuses a visitor for a while after too many wrong passwords. Kept in memory: a restart clears it. */
class LoginLimiter(private val clock: Clock) {
    private class Attempts(val failures: MutableList<Instant> = mutableListOf(), var refusedUntil: Instant? = null)

    private val visitors = mutableMapOf<String, Attempts>()

    @Synchronized
    fun isRefused(visitor: String): Boolean = visitors[visitor]?.refusedUntil?.isAfter(clock.instant()) ?: false

    @Synchronized
    fun wrongPassword(visitor: String) {
        val now = clock.instant()
        forgetOldVisitors(now)
        val attempts = visitors.getOrPut(visitor) { Attempts() }
        attempts.failures.removeAll { it <= now - WINDOW }
        attempts.failures += now
        if (attempts.failures.size >= MAX_FAILURES) {
            attempts.refusedUntil = now + WINDOW
            attempts.failures.clear()
        }
    }

    @Synchronized
    fun signedIn(visitor: String) {
        visitors.remove(visitor)
    }

    val rememberedVisitors: Int @Synchronized get() = visitors.size

    private fun forgetOldVisitors(now: Instant) {
        visitors.values.removeIf { attempts ->
            attempts.failures.all { it <= now - WINDOW } && attempts.refusedUntil?.isAfter(now) != true
        }
    }

    companion object {
        const val MAX_FAILURES = 5
        val WINDOW: Duration = Duration.ofMinutes(15)
    }
}
