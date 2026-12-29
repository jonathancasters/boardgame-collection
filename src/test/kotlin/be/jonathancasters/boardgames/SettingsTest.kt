package be.jonathancasters.boardgames

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class SettingsTest {
    private val complete = mapOf(
        "DB_PASSWORD" to "database secret",
        "OWNER_USERNAME" to "jonathan",
        "OWNER_PASSWORD" to "14 characters!",
        "OWNER_NAME" to "Jonathan",
    )

    private fun problemWith(name: String, value: String) = problemsIn(complete + (name to value)).single()

    @Test
    fun `starts only with complete settings, and names what is wrong`() {
        assertEquals(emptyList(), problemsIn(complete))
        assertEquals(4, problemsIn(emptyMap()).size)
        assertContains(problemWith("DB_PASSWORD", " "), "DB_PASSWORD is missing")
        assertContains(problemWith("OWNER_PASSWORD", "13 characters"), "at least 14")
        assertContains(problemWith("OWNER_NAME", "a".repeat(51)), "OWNER_NAME")
    }

    @Test
    fun `does not repeat a password it refuses`() =
        assertEquals("OWNER_PASSWORD cannot contain \${", problemWith("OWNER_PASSWORD", "very\${secret}password"))
}
