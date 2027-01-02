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
    private val notBuiltYet = emptySet<String>()

    /** Specs move from changes/ to specs/ when a change is archived. The archive itself holds old copies. */
    private val specs: List<File> = File("openspec").walk().onEnter { it.name != "archive" }.filter { it.name == "spec.md" }.toList()

    /** What an open change takes away is not expected any more. */
    private val removed: Set<String> = specs.flatMap { spec -> requirementsIn(spec.readText().substringAfter("## REMOVED Requirements", "")).map { "${spec.parentFile.name} / ${it.first}" } }.toSet()

    private val scenarios: Set<String> = specs.flatMap { spec ->
        requirementsIn(spec.readText()).filter { "${spec.parentFile.name} / ${it.first}" !in removed }
            .flatMap { (_, text) -> scenarioTitle.findAll(text).map { "${spec.parentFile.name} / ${it.groupValues[1].trim()}" } }
    }.toSet()

    /** The title of each requirement, with its text. */
    private fun requirementsIn(text: String): List<Pair<String, String>> =
        text.split("### Requirement: ").drop(1).map { it.substringBefore("\n").trim() to it }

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
