package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.ComplexityLevel
import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.Status
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.Play
import be.jonathancasters.boardgames.ratings.GameRatings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CollectionStatisticsTest : StatisticsSamples() {
    private fun statistics(
        games: List<Game> = emptyList(), plays: List<Play> = emptyList(), ratings: Map<Long, GameRatings> = emptyMap(),
        interests: Map<Long, List<Person>> = emptyMap(), lentOut: Set<Long> = emptySet(), year: Int? = null,
    ) = CollectionStatistics(Counted(games, plays, ratings), people, interests, lentOut, year, today)

    @Test
    @Covers("statistics / Plays per month", "statistics / Another year")
    fun `counts the plays of each month of a year`() {
        val plays = listOf(play(1, "2027-01-01", 2), play(1, "2027-01-31"), play(1, "2027-02-10"), play(1, "2026-12-28", 7))
        val statistics = statistics(listOf(game(1)), plays)
        val months = statistics.year!!.months
        assertEquals(listOf(3, 1, 0), months.all.take(3).map { it.times })
        assertEquals(listOf(false, false, true), months.all.take(3).map { it.isToCome })
        assertEquals(5, months.top, "three plays do not fill the chart")
        assertEquals(listOf(2027, 2026), statistics.years)

        val before = statistics(listOf(game(1)), plays, year = 2026).year!!
        assertEquals(listOf(2026, 7, 7), listOf(before.year, before.months.all.last().times, before.months.top))
        assertEquals(2027, statistics(listOf(game(1)), plays, year = 2020).year!!.year)
        assertNull(statistics(listOf(game(1))).year)
    }

    @Test
    @Covers("statistics / Sold game")
    fun `a sold game only counts in its month`() {
        val plays = listOf(play(1, "2027-01-05", 5, anna), play(2, "2027-01-06", 2, bram), play(3, "2027-01-06", 3, bram, anna), play(3, "2027-01-07"))
        val statistics = statistics(listOf(game(1, status = Status.SOLD), game(2), game(3)), plays)
        val year = statistics.year!!
        assertEquals(listOf(3L to 4, 2L to 2), year.mostPlayed.map { it.of.id to it.number })
        assertEquals(listOf(bram to 5, anna to 3, jonathan to 1), year.players.map { it.of to it.number })
        assertEquals(11, year.months.all.sumOf { it.times })
        assertEquals(listOf(2, 6, 2), statistics.run { listOf(gameCount, playCount, playedGameCount) })
    }

    @Test
    @Covers("statistics / Somebody asked", "statistics / Never played")
    fun `games that somebody asked for wait at the front, then what was never played`() {
        val games = listOf("Azul", "Root", "Coup", "Dixit", "Uno", "Lent", "Just played").mapIndexed { id, name -> game(id + 1L, name) }
        val plays = listOf(play(3, "2027-01-02"), play(4, "2027-01-01"), play(4, "2027-01-05"), play(5, "2027-02-09"), play(7, "2027-01-20"))
        val statistics = statistics(games, plays, mapOf(2L to scores(jonathan to 9)), interests = mapOf(5L to listOf(anna, bram), 3L to listOf(jonathan), 6L to listOf(anna)), lentOut = setOf(6))
        assertEquals(listOf("Uno", "Root", "Azul", "Coup", "Dixit"), statistics.waiting.map { it.game.name })
        assertEquals(listOf<Person>(anna, bram), statistics.waiting.first().askedBy)
    }

    @Test
    @Covers("statistics / Gap", "statistics / Unknown complexity")
    fun `shows for how many players there is nothing to play`() {
        val offer = statistics(listOf(game(1, players = 2..4, complexity = "3.5"), game(2, players = 4..12, complexity = "1.2"), game(3, complexity = "3.5"), game(4, players = 1..2))).offer
        assertEquals(listOf(0, 1, 1, 1, 0, 0, 0, 0), offer.rows[ComplexityLevel.CHALLENGING])
        assertEquals(listOf(0, 0, 0, 1, 1, 1, 1, 1), offer.rows[ComplexityLevel.EASY])
        assertEquals(2, offer.missing)
        assertEquals(listOf(0, 1, 1, 2, 4), Offer(mapOf(ComplexityLevel.EASY to listOf(0, 1, 5, 6, 20, 0, 0, 0)), 0).let { shades -> listOf(0, 1, 5, 6, 20).map(shades::shade) })
    }

    @Test
    @Covers("statistics / Usually with four")
    fun `knows with how many people usually sit at the table`() {
        val games = listOf(game(1, players = 4..5), game(2, players = 2..3))
        fun of(vararg numbers: Int) = statistics(games, numbers.map { play(1, "2027-01-02", 3, *people.take(it).toTypedArray()) })
        fun sizes(vararg numbers: Int) = of(*numbers).tableSizes
        assertEquals(1, of(4, 4, 2, 4, 4).suitingUsual, "also without a complexity")
        assertEquals(listOf(0, 1, 0, 4, 0, 0, 0, 0) to 4, sizes(4, 4, 2, 4, 4)?.let { it.numbers to it.usual })
        assertNull(sizes(4, 4, 2, 4, 0), "nobody was ticked once, so four plays are left")
        assertNull(sizes(4, 4, 2, 2, 3)!!.usual)
    }

    @Test
    @Covers("statistics / Bought but not played")
    fun `compares what is owned with what is played`() {
        val games = (1L..4L).map { game(it, kinds = setOf("Animals", "Farming")) } + (5L..7L).map { game(it, kinds = setOf("Economic")) } + game(8, kinds = setOf("Party Game"))
        val plays = listOf(play(1, "2027-01-02", 8), play(2, "2027-01-02"), play(8, "2027-01-02"))
        assertEquals(listOf(Kind("Animals", 4, 2), Kind("Farming", 4, 2), Kind("Economic", 3, 0)), statistics(games, plays).kinds)
        assertEquals(emptyList(), statistics(games, plays.drop(1)).kinds)
    }

    @Test
    @Covers("statistics / More complex than it looks", "statistics / One answer")
    fun `compares the complexity with how complex a game felt`() {
        val games = listOf(game(1, complexity = "3.3"), game(2, complexity = "2.0"), game(3), game(4, complexity = "1.0"), game(5, complexity = "3.0"))
        val (normal, challenging) = ComplexityLevel.NORMAL to ComplexityLevel.CHALLENGING
        val ratings = mapOf(
            1L to felt(anna to normal, bram to normal),
            2L to felt(anna to challenging, bram to challenging),
            3L to felt(anna to challenging, bram to challenging),
            4L to felt(anna to challenging),
            5L to felt(anna to challenging, bram to challenging),
        )
        assertEquals(listOf(FeltComplexity(games[1], 2.0, 3.5, 2), FeltComplexity(games[0], 3.3, 2.5, 2)), statistics(games, ratings = ratings).feltComplexities)
    }

    @Test
    @Covers("statistics / Strict for the same games")
    fun `judges people by the same games`() {
        val shared = (1L..5L).associateWith { scores(anna to 6, bram to 8, cato to 8) }
        val statistics = statistics((1L..8L).map { game(it) }, ratings = shared + mapOf(6L to scores(anna to 10), 7L to scores(daan to 1, anna to 6), 8L to scores(bram to 1)))
        assertEquals(listOf<Person>(anna, bram, cato), statistics.strictness.map { it.person })
        assertEquals(-5 / 6.0, statistics.strictness.first().difference, 1e-9)
        assertEquals(listOf(0.0, 0.25, 0.5, 1.0), listOf(-4.0, -1.5, 0.0, 3.0).map { Strictness(anna, it).place })
    }
}
