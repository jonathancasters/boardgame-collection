package be.jonathancasters.boardgames.plays

import be.jonathancasters.boardgames.Covers
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlaytimesTest {
    private val start = LocalDate.of(2027, 1, 2)

    private fun play(id: Long, day: Long, players: Int, minutes: Int?, times: Int = 1) =
        Play(id, gameId = 7, PlayDetails(start.plusDays(day), times, playerIds = (1L..players).toSet(), minutes = minutes))

    @Test
    @Covers("playtimes / First play")
    fun `the first play does not count, whenever it was logged`() {
        val playtimes = Playtimes(listOf(play(1, day = 5, players = 3, minutes = 70), play(2, day = 6, players = 3, minutes = 80), play(3, day = 0, players = 3, minutes = 120)))
        assertEquals(mapOf(3 to 75), playtimes.averages(7))
        assertEquals(70..80, playtimes.of(7, 3))
    }

    @Test
    @Covers("playtimes / More than once in a row")
    fun `knows one game, for each number of players`() {
        val playtimes = Playtimes(listOf(play(1, 0, 2, null), play(2, 0, 4, 90), play(3, 1, 2, 45, times = 3), play(4, 2, 0, 200), play(5, 3, 3, null)))
        assertEquals(listOf(2 to 15, 4 to 90), playtimes.averages(7).toList())
        assertNull(playtimes.of(7, 3))
        assertNull(playtimes.of(8, 2))
    }
}
