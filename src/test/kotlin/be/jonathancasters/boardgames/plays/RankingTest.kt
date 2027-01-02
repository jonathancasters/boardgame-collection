package be.jonathancasters.boardgames.plays

import arrow.core.left
import be.jonathancasters.boardgames.Covers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RankingTest {
    private val highest = Ranking(lowestWins = false)
    private val lowest = Ranking(lowestWins = true)

    /** Players 1, 2 and so on, each with the place that the owner gave, and points. */
    private fun given(vararg standings: Pair<Int?, Int?>, othersWon: Int = 0) =
        Competed(standings.mapIndexed { index, (place, points) -> index + 1L to Standing(place, points, isGiven = place != null) }.toMap(), othersWon)

    private fun Ranking.placesOf(competed: Competed, others: Int = competed.othersWon) = rank(competed, others).getOrNull()?.standings?.values?.map { it.place }

    @Test
    @Covers("play-results / Scores make the places")
    fun `scores make the places`() {
        assertEquals(listOf<Int?>(1, 2, 2, 4), highest.placesOf(given(null to 72, null to 65, null to 65, null to 3)))
        assertEquals(listOf<Int?>(1, 1, 3), highest.placesOf(given(null to 72, null to 72, null to 65)))
        assertEquals(listOf<Int?>(2, 3, 1), lowest.placesOf(given(null to 30, null to 41, null to -3)))
    }

    @Test
    @Covers("play-results / Tie-break")
    fun `a given place goes before the scores`() {
        assertEquals(listOf<Int?>(1, 2, 3), highest.placesOf(given(1 to 65, null to 65, null to 40)))
        assertEquals(listOf<Int?>(1, 2, 3), highest.placesOf(given(null to 72, 2 to 65, null to 65)))
        assertEquals(listOf<Int?>(1, 2, 2, 4), highest.placesOf(given(null to 72, 2 to 65, 2 to 60, null to 50)))
        assertEquals(listOf<Int?>(1, 5, 2), highest.placesOf(given(1 to 12, 5 to 30, null to 41)))
    }

    @Test
    fun `nobody knows the scores of somebody outside the app`() {
        assertEquals(listOf<Int?>(3, 2, 4), highest.placesOf(given(null to 65, null to 90, null to 40, othersWon = 1)))
        assertEquals(listOf(1, null), highest.placesOf(given(1 to 65, null to 40), others = 1))
        assertEquals(ResultProblem.NO_WINNER.left(), highest.rank(given(null to 65, null to 40), others = 1))
    }

    @Test
    fun `without a winner or all scores, there is no result`() {
        assertEquals(ResultProblem.NO_WINNER.left(), highest.rank(given(null to null, null to 65), others = 0))
        assertEquals(ResultProblem.NO_WINNER.left(), highest.rank(given(2 to null, 3 to null), others = 0))
        assertEquals(listOf(1, null), highest.placesOf(given(1 to null, null to 65)))
    }

    @Test
    fun `after somebody leaves, the others move up`() {
        fun places(competed: Competed, others: Int = 0) = highest.among(setOf(2, 3), competed, others)?.standings?.values?.map { it.place }
        assertEquals(listOf<Int?>(2, 1), places(highest.rank(given(null to 72, null to 40, null to 65), 0).getOrNull()!!))
        assertEquals(listOf<Int?>(1, 2), places(given(2 to null, 1 to null, 3 to null)))
        assertEquals(listOf<Int?>(1, 2), places(given(1 to null, 2 to null, 3 to null)))
        assertEquals(listOf(1, 3, null), highest.among(setOf(1, 3, 4), given(1 to null, 3 to null, 4 to null, null to null), others = 0)?.standings?.values?.map { it.place })
        assertEquals(listOf<Int?>(1, 3), highest.among(setOf(1, 2), given(1 to null, 3 to null, 4 to null, othersWon = 1), others = 1)?.standings?.values?.map { it.place })
        assertNull(places(given(1 to null, null to 5, null to null)))
    }

    @Test
    fun `somebody who was forgotten does not undo the result`() {
        val result = highest.rank(given(null to 72, null to 65), 0).getOrNull()!!
        assertEquals(result.standings + (3L to Standing()), highest.among(setOf(1, 2, 3), result, others = 0)?.standings)
    }
}
