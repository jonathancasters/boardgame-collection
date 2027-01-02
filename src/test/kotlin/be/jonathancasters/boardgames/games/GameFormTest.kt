package be.jonathancasters.boardgames.games

import arrow.core.getOrElse
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.GameProblem.BGG_INVALID
import be.jonathancasters.boardgames.games.GameProblem.DESCRIPTION_TOO_LONG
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
    private val azul = GameForm(name = "Azul")

    private fun problems(form: GameForm): List<GameProblem> =
        form.toDetails().fold({ it }, { emptyList() })

    private fun details(form: GameForm) = form.toDetails().getOrElse { error("$it") }

    @Test
    fun `reads everything that was filled in`() {
        val form = GameForm(" Azul ", "2", "4", "30", "45", "1,76", "230802", setOf(1, 2), " Tiles.\r\nPretty! ", "youtu.be/abc", setOf(BoxLanguage.DUTCH))
        assertEquals(GameDetails("Azul", 2..4, 30..45, "1.76".toBigDecimal(), 230802, setOf(1, 2), "Tiles.\nPretty!", "https://youtu.be/abc", setOf(BoxLanguage.DUTCH)), details(form))
    }

    @Test
    fun `needs a name`() {
        assertEquals(listOf(NAME_MISSING), problems(GameForm(name = " ")))
        assertEquals(listOf(NAME_TOO_LONG), problems(azul.copy(name = "a".repeat(151))))
        assertEquals(emptyList(), problems(azul.copy(name = "a".repeat(150))))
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
