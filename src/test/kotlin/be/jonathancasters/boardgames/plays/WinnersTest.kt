package be.jonathancasters.boardgames.plays

import be.jonathancasters.boardgames.Covers
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WinnersTest {
    private val anna = 1L
    private val bram = 2L
    private var day = LocalDate.of(2027, 1, 1)

    private fun play(result: PlayResult, expansions: Set<Long> = emptySet()): Play {
        day = day.plusDays(1)
        return Play(day.dayOfYear.toLong(), 7, PlayDetails(day, expansionIds = expansions, playerIds = setOf(anna, bram)), result = result)
    }

    private fun won(by: Long, points: Int? = null, other: Int? = null) =
        play(Competed(mapOf(by to Standing(1, points), (if (by == anna) bram else anna) to Standing(2, other))))

    private fun winners(vararg plays: Play, lowestWins: Boolean = false) = Winners(plays.toList().shuffled(), lowestWins)

    @Test
    fun `who won most often`() {
        val winners = winners(won(anna), won(anna), won(bram))
        assertEquals(Winners.Champions(setOf(anna), 2, 3), winners.champions)
        assertEquals(setOf(bram), winners.last?.people)

        assertNull(winners(won(anna), won(anna)).champions, "too early")
        assertEquals(setOf(anna, bram), winners(won(anna), won(bram), won(anna), won(bram)).champions?.people)
        val outsider = play(Competed(mapOf(anna to Standing(2)), othersWon = 1))
        assertNull(winners(won(anna), won(bram), outsider).champions, "nobody won twice")
        assertEquals(Winners.Won(emptySet(), others = true, outsider.details.date), winners(outsider).last)
    }

    @Test
    fun `not with three champions`() {
        fun wonBy(id: Long) = play(Competed(mapOf(id to Standing(1), 9L to Standing(2))))
        assertNull(winners(*listOf(1L, 2L, 3L, 1L, 2L, 3L).map(::wonBy).toTypedArray()).champions)
    }

    @Test
    @Covers("play-results / Three out of five")
    fun `how often the game was beaten`() {
        val plays = listOf(Ending.LOST, Ending.WON, Ending.WON, Ending.LOST, Ending.WON, Ending.SCORED).map { play(Together(it)) }
        assertEquals(Winners.Beaten(3, 5), winners(*plays.toTypedArray()).beaten)
        assertNull(winners(play(Together(Ending.SCORED, 21))).beaten)
    }

    @Test
    @Covers("play-results / Better score, but not first")
    fun `the best score is one that somebody won with`() {
        val first = won(anna, 98, 98)
        assertEquals(Winners.BestScore(98, setOf(anna), first.details.date, emptySet()), winners(first, won(bram, 98, 12), won(anna, 97, 3)).best)
        assertEquals(65, winners(won(anna, 65, 70)).best?.points)
        assertEquals(-3, winners(won(anna, -3, 60), won(anna, 5, 60), lowestWins = true).best?.points)
        assertEquals(21 to emptySet(), winners(won(anna, 98, 2), play(Together(Ending.SCORED, 21)), play(Together(Ending.LOST, 30))).best?.let { it.points to it.people })
        assertNull(winners(won(anna)).best)
    }

    @Test
    @Covers("play-results / Alone at the table")
    fun `playing alone is no win over other people`() {
        val alone = Play(99, 7, PlayDetails(LocalDate.of(2027, 3, 1), playerIds = setOf(anna)), result = Together(Ending.WON, 95))
        assertEquals(87, winners(won(anna, 87, 2), alone).best?.points)
        assertNull(winners(alone).beaten)
        assertEquals(Winners.Beaten(1, 1), winners(alone.copy(others = 1)).beaten)
    }
}
