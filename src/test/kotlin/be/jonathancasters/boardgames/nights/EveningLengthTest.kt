package be.jonathancasters.boardgames.nights

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.Status
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EveningLengthTest {
    private fun game(minutes: IntRange?) = Game(1, "code", null, Status.OWNED, GameDetails("Azul", playtime = minutes))

    private fun lengthOf(vararg minutes: IntRange?) = EveningLength.of(minutes.map(::game))

    @Test
    fun `adds up the playtimes and the time to start, in quarters of an hour`() {
        assertEquals(EveningLength(45, 60), lengthOf(30..45))
        assertEquals(EveningLength(120, 165), lengthOf(30..45, 60..90))
        assertEquals(EveningLength(30, 45), lengthOf(20..25))
    }

    @Test
    fun `leaves out what is unknown`() {
        assertEquals(EveningLength(75, 75), lengthOf(60..60, null))
        assertNull(lengthOf(null))
        assertNull(lengthOf())
    }

    @Test
    fun `can end after midnight`() {
        assertEquals(LocalTime.of(23, 45) to LocalTime.of(0, 30), EveningLength(105, 150).endsBetween(LocalTime.of(22, 0)))
        assertNull(EveningLength(105, 1440).endsBetween(LocalTime.of(22, 0)))
    }
}
