package be.jonathancasters.boardgames

import java.io.File
import java.time.Duration
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

class SettingsTest {
    private val complete = mapOf(
        "DB_PASSWORD" to "database secret",
        "OWNER_USERNAME" to "jonathan",
        "OWNER_PASSWORD" to "14 characters!",
        "OWNER_NAME" to "Jonathan",
        "PUBLIC_URL" to "http://localhost:8080",
    )

    private fun problemWith(name: String, value: String) = problemsIn(complete + (name to value)).single()

    @Test
    fun `starts only with complete settings, and names what is wrong`() {
        assertEquals(emptyList(), problemsIn(complete))
        assertEquals(4, problemsIn(emptyMap()).size)
        assertContains(problemWith("DB_PASSWORD", " "), "DB_PASSWORD is missing")
        assertContains(problemWith("OWNER_PASSWORD", "13 characters"), "at least 14")
        listOf("games.example.com", "https://my games").forEach { assertContains(problemWith("PUBLIC_URL", it), "not a web address") }
        assertContains(problemWith("OWNER_NAME", "a".repeat(51)), "OWNER_NAME")
    }

    @Test
    fun `reads each secret from a file with its name`(@TempDir folder: File) {
        assertEquals(emptyMap(), secretsIn(File(folder, "nothing")))
        File(folder, "DB_PASSWORD").writeText("a secret \n")
        assertEquals(mapOf("DB_PASSWORD" to "a secret "), secretsIn(folder))
    }

    @Test
    fun `knows which addresses will last on paper`() {
        fun lasts(address: String) = AppSettings(address, false, "", LocalDate.EPOCH, "", "", "", "", Duration.ZERO, Duration.ZERO, DeepLSettings("", emptyList(), Duration.ZERO), PushSettings(emptyList(), Duration.ZERO, Duration.ZERO), OwnerSettings("", "", "")).hasLastingAddress
        assertTrue(lasts("https://games.example.com"))
        listOf(
            "http://games.example.com", "https://localhost", "https://192.168.1.10", "https://203.0.113.7", "https://[2001:db8::1]",
            "https://server.LOCAL.", "https://games.fritz.box",
        ).forEach { assertFalse(lasts(it), it) }
    }

    @Test
    fun `does not repeat a password it refuses`() =
        assertEquals("OWNER_PASSWORD cannot contain \${", problemWith("OWNER_PASSWORD", "very\${secret}password"))
}
