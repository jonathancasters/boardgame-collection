package be.jonathancasters.boardgames.games

import arrow.core.getOrElse
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.GameProblem.BGG_INVALID
import be.jonathancasters.boardgames.games.GameProblem.DESCRIPTION_TOO_LONG
import be.jonathancasters.boardgames.games.GameProblem.MECHANICS_TOO_MANY
import be.jonathancasters.boardgames.games.GameProblem.MECHANIC_MISSING
import be.jonathancasters.boardgames.games.GameProblem.NAME_MISSING
import be.jonathancasters.boardgames.games.GameProblem.NAME_TOO_LONG
import be.jonathancasters.boardgames.games.GameProblem.PLAYERS_INCOMPLETE
import be.jonathancasters.boardgames.games.GameProblem.PLAYERS_INVALID
import be.jonathancasters.boardgames.games.GameProblem.PLAYERS_REVERSED
import be.jonathancasters.boardgames.games.GameProblem.PLAYTIME_INVALID
import be.jonathancasters.boardgames.games.GameProblem.PLAYTIME_REVERSED
import be.jonathancasters.boardgames.games.GameProblem.COMPLEXITY_INVALID
import kotlin.test.Test
import kotlin.test.assertEquals

class GameFormTest {
    private val azul = GameForm(name = "Azul", mechanic = "4")

    private fun problems(form: GameForm, isExpansion: Boolean = false): List<GameProblem> =
        form.toDetails(isExpansion).fold({ it }, { emptyList() })

    private fun details(form: GameForm) = form.toDetails(isExpansion = false).getOrElse { error("$it") }

    @Test
    fun `reads everything that was filled in`() {
        val form = GameForm(" Azul ", "4", setOf(4, 5, 6, 7), "2", "4", "30", "45", "1,76", "230802", setOf(1, 2), " Tiles.\r\nPretty! ", "youtu.be/abc", setOf(BoxLanguage.DUTCH))
        assertEquals(GameDetails("Azul", 4, 2..4, 30..45, "1.76".toBigDecimal(), 230802, setOf(1, 2), "Tiles.\nPretty!", setOf(5, 6, 7), "https://youtu.be/abc", setOf(BoxLanguage.DUTCH)), details(form))
    }

    @Test
    fun `needs a name, and a mechanic unless it is an expansion`() {
        assertEquals(listOf(NAME_MISSING, MECHANIC_MISSING), problems(GameForm(name = " ")))
        assertEquals(emptyList(), problems(GameForm(name = "Pearlbrook"), isExpansion = true))
        assertEquals(listOf(NAME_TOO_LONG), problems(azul.copy(name = "a".repeat(151))))
        assertEquals(emptyList(), problems(azul.copy(name = "a".repeat(150))))
    }

    @Test
    @Covers("game-collection / The same twice")
    fun `takes three extra mechanics, without the main one`() {
        assertEquals(listOf(MECHANICS_TOO_MANY), problems(azul.copy(extraMechanics = setOf(1, 2, 3, 5))))
        assertEquals(setOf(1L, 2, 3), details(azul.copy(extraMechanics = setOf(1, 2, 3, 4))).extraMechanicIds)
        assertEquals(listOf(MECHANIC_MISSING, MECHANICS_TOO_MANY), problems(GameForm("Azul", extraMechanics = setOf(1, 2, 3, 4))))
    }

    @Test
    fun `a description is short, or not there`() {
        assertEquals("a".repeat(500), details(azul.copy(description = "a".repeat(500))).description)
        assertEquals(listOf(DESCRIPTION_TOO_LONG), problems(azul.copy(description = "a".repeat(501))))
        assertEquals(null, details(azul.copy(description = " \n ")).description)
    }

    @Test
    @Covers("game-collection / Not an address")
    fun `a video is an address on the web`() {
        listOf("javascript:alert(1)", "watch it with Anna", "https://", "ftp://example.com/a", "https://me:secret@example.com", "https://example.com/" + "a".repeat(1000)).forEach {
            assertEquals(listOf(GameProblem.VIDEO_INVALID), problems(azul.copy(rulesVideo = it)), it)
        }
        assertEquals(null, details(azul.copy(rulesVideo = " ")).rulesVideo)
        assertEquals("https://example.com/go?to=https://youtu.be/a", details(azul.copy(rulesVideo = "example.com/go?to=https://youtu.be/a")).rulesVideo)
    }

    @Test
    fun `checks the player counts`() {
        assertEquals(listOf(PLAYERS_REVERSED), problems(azul.copy(minPlayers = "5", maxPlayers = "2")))
        assertEquals(listOf(PLAYERS_INCOMPLETE), problems(azul.copy(minPlayers = "2")))
        assertEquals(listOf(PLAYERS_INCOMPLETE), problems(azul.copy(maxPlayers = "2")))
        listOf("0", "100", "two").forEach { assertEquals(listOf(PLAYERS_INVALID), problems(azul.copy(minPlayers = it, maxPlayers = "4")), it) }
        assertEquals(1..99, details(azul.copy(minPlayers = "1", maxPlayers = "99")).players)
    }

    @Test
    fun `checks the playtime and the complexity`() {
        fun playtime(from: String, to: String) = details(azul.copy(minPlaytime = from, maxPlaytime = to)).playtime
        assertEquals(listOf(40..80, 45..45, 45..45, 60..60, null), listOf(playtime("40", "80"), playtime("45", ""), playtime(" ", "45"), playtime("60", "60"), playtime("", "")))
        assertEquals(1..6000, playtime("1", "6000"))
        assertEquals(listOf(PLAYTIME_REVERSED), problems(azul.copy(minPlaytime = "80", maxPlaytime = "40")))
        listOf("0", "6001", "1.5").forEach {
            assertEquals(listOf(PLAYTIME_INVALID), problems(azul.copy(minPlaytime = it, maxPlaytime = "45")), it)
            assertEquals(listOf(PLAYTIME_INVALID), problems(azul.copy(minPlaytime = "45", maxPlaytime = it)), it)
        }
        listOf("0.99", "5.01", "2.345", "heavy").forEach { assertEquals(listOf(COMPLEXITY_INVALID), problems(azul.copy(complexity = it)), it) }
        listOf("1", "5.0").forEach { assertEquals(emptyList(), problems(azul.copy(complexity = it)), it) }
    }

    @Test
    fun `accepts a BoardGameGeek number or address`() {
        assertEquals(230802, details(azul.copy(bgg = "https://boardgamegeek.com/boardgame/230802/azul")).bggId)
        assertEquals(199793, details(azul.copy(bgg = "https://boardgamegeek.com/boardgameexpansion/199793")).bggId)
        listOf("0", "azul", "https://example.com/boardgame/3").forEach { assertEquals(listOf(BGG_INVALID), problems(azul.copy(bgg = it)), it) }
    }

    @Test
    @Covers("game-collection / Boundary value")
    fun `complexity levels meet at 2, 3 and 4`() {
        val levels = listOf("1.99", "2", "3.0", "3.01", "4", "4.01").map { ComplexityLevel.of(it.toBigDecimal()) }
        assertEquals(listOf(ComplexityLevel.EASY, ComplexityLevel.NORMAL, ComplexityLevel.NORMAL, ComplexityLevel.CHALLENGING, ComplexityLevel.CHALLENGING, ComplexityLevel.HARD), levels)
    }
}
