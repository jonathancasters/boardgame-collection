package be.jonathancasters.boardgames

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Names the scenarios from the OpenSpec specs that a test proves, as "capability / scenario".
 * [SpecCoverageTest] checks that every scenario of a built feature has a test.
 */
@Target(AnnotationTarget.FUNCTION)
annotation class Covers(vararg val scenarios: String)

class SpecCoverageTest {
    /** Specs that are written but not built yet. Remove a line when its feature is built. */
    private val notBuiltYet = setOf("game-collection", "ratings", "language-choice", "play-tracking", "qr-codes")

    /** Specs move from changes/ to specs/ when a change is archived. The archive itself holds old copies. */
    private val scenarios: Set<String> = File("openspec").walk()
        .onEnter { it.name != "archive" }
        .filter { it.name == "spec.md" }
        .flatMap { spec -> scenarioTitle.findAll(spec.readText()).map { "${spec.parentFile.name} / ${it.groupValues[1].trim()}" } }
        .toSet()

    private val covered: Set<String> = File("src/test/kotlin").walk()
        .filter { it.extension == "kt" && it.name != "Spec.kt" }
        .flatMap { file -> coversAnnotation.findAll(file.readText()).flatMap { quoted.findAll(it.value) }.map { it.groupValues[1] } }
        .toSet()

    @Test
    fun `every scenario of a built feature has a test`() {
        val built = scenarios.filterNot { it.substringBefore(" / ") in notBuiltYet }.toSet()
        assertTrue(built.isNotEmpty(), "No specs found")
        assertEquals(emptySet(), built - covered)
    }

    @Test
    fun `tests only name scenarios that exist`() = assertEquals(emptySet(), covered - scenarios)

    private companion object {
        val scenarioTitle = Regex("^#### Scenario: (.+)$", RegexOption.MULTILINE)
        val coversAnnotation = Regex("@Covers\\([^)]*\\)")
        val quoted = Regex("\"([^\"]+)\"")
    }
}
