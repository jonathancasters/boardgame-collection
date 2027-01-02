package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.ComplexityLevel
import be.jonathancasters.boardgames.plays.Play
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class MyStatisticsTest : StatisticsSamples() {
    private val games = listOf(game(1, "Azul"), game(2, "Root"), game(3, "Coup"))
    private val azul = games[0]
    private val root = games[1]
    private val coup = games[2]

    private fun yearOf(today: String, vararg plays: Play, asked: Int? = null) =
        MyYear.of(anna, Counted(games, plays.toList(), emptyMap()), asked, LocalDate.parse(today), firstYear = 2027)

    @Test
    @Covers("statistics / This year", "statistics / Own plays")
    fun `adds up the year`() {
        val plays = arrayOf(play(1, "2027-01-02", 1, anna, minutes = 45), play(1, "2027-01-03", 1, anna), play(2, "2027-02-01", 1, anna), play(3, "2027-02-01", 1, bram, minutes = 30), play(1, "2027-02-02"))
        val year = yearOf("2027-03-01", *plays)!!
        assertEquals(listOf(2027, 3, 2, 45), listOf(year.year, year.timesPlayed, year.differentGames, year.minutes))
        assertEquals(listOf(azul to 2, root to 1), year.mostPlayed.map { it.of to it.number })
        assertNull(year.newGames, "in the first year, everything would be new")
        assertEquals(false to null, year.hasBars to year.months)

        val more = yearOf("2027-03-01", *plays, play(3, "2027-02-02", 2, anna))!!
        assertEquals(true to listOf(2, 3), more.hasBars to more.months?.all?.take(2)?.map { it.times })
        assertFalse(yearOf("2027-03-01", play(1, "2027-01-02", 1, anna))!!.hasBars)
    }

    @Test
    fun `says how many games do not fit in the list, and draws no bars of the same length`() {
        val many = (1L..8L).map { game(it) }
        val year = MyYear.of(anna, Counted(many, many.map { play(it.id, "2027-01-02", 2, anna) }, emptyMap()), null, LocalDate.parse("2027-03-01"), 2027)!!
        assertEquals(8 to false, year.mostPlayed.size + year.moreGames to year.hasBars)
        assertEquals(true, year.moreGames > 0)
    }

    @Test
    @Covers("statistics / New to her", "statistics / January", "statistics / Another year of her own")
    fun `looks back until there is something to tell`() {
        val last = play(1, "2028-05-01", 1, anna)
        assertEquals(2028, yearOf("2029-01-02", last)!!.year)
        val now = arrayOf(last, play(1, "2029-01-08", 1, anna), play(2, "2029-01-08", 1, anna))
        val year = yearOf("2029-01-09", *now)!!
        assertEquals(listOf(2029, 2, 1), listOf(year.year, year.timesPlayed, year.newGames))
        assertEquals(listOf(2029, 2028), year.years)
        assertEquals(listOf(2028, 2029), listOf(2028, 2020).map { yearOf("2029-01-09", *now, asked = it)!!.year })
        assertNull(yearOf("2029-01-02"))
    }

    @Test
    @Covers("statistics / Favourite game", "statistics / Favourite mechanic", "statistics / Nothing stands out")
    fun `knows what someone likes best`() {
        val (dice, cards) = "Dice Rolling" to "Hand Management"
        val games = (1L..6L).map { game(it, kinds = setOf(if (it < 5) dice else cards), complexity = "1.5") }
        fun of(vararg given: Int) = taste(given.withIndex().associate { (index, score) -> index + 1L to scores(anna to score, bram to 1) }, games).of(anna)
        val mine = of(9, 9, 8, 9, 9, 3)
        assertEquals(listOf(Favourite(dice, 8.75, 4), Favourite(dice, 8.75, 4)), listOf(mine.mechanism, mine.category))
        assertEquals(listOf(1L, 2L, 4L, 5L) to 9, mine.favourites.map { it.id } to mine.highestScore)
        assertNull(mine.level, "all games are as easy as each other")
        assertEquals(dice, of(8, 8, 8, 8, 3, 3).mechanism?.of)
        assertNull(of(7, 7, 7, 7, 7, 7).mechanism)
        assertNull(of(9, 9, 9).mechanism, "too few games")
        assertNull(taste(emptyMap(), games).of(anna).highestScore)

        val levels = listOf(game(1, complexity = "1.5"), game(2, complexity = "1.5"), game(3, complexity = "3.5"), game(4, complexity = "3.5"))
        val level = taste(listOf(5, 6, 9, 8).withIndex().associate { (index, score) -> index + 1L to scores(anna to score) }, levels).of(anna).level
        assertEquals(Favourite(ComplexityLevel.CHALLENGING, 8.5, 2), level)
    }

    @Test
    fun `many good games beat a few that are a little better`() {
        val games = (1L..14L).map { game(it, kinds = setOf(if (it <= 8) "Many" else if (it <= 12) "Few" else "Bad")) }
        fun favouriteWith(vararg few: Int) = (listOf(9, 9, 9, 8, 8, 8, 8, 8) + few.toList() + listOf(2, 2))
            .withIndex().associate { (index, score) -> index + 1L to scores(anna to score) }.let { taste(it, games).of(anna).mechanism?.of }
        assertEquals("Many", favouriteWith(9, 9, 8, 8))
        assertEquals("Few", favouriteWith(10, 10, 10, 10), "but not four that are a lot better")
    }

    @Test
    @Covers("statistics / Biggest difference")
    fun `shows where someone stands apart from at least two others`() {
        val ratings = mapOf(1L to scores(anna to 8, bram to 6, cato to 7), 2L to scores(anna to 3, bram to 9, cato to 8), 3L to scores(anna to 1, bram to 9), 4L to scores(anna to 7, bram to 7, cato to 7), 5L to scores(bram to 1, cato to 9))
        val apart = taste(ratings).of(anna).standsApart
        assertEquals(listOf(2L to listOf(8, 9), 1L to listOf(6, 7)), apart.map { it.game.id to it.others })
        assertEquals(-5.5, apart.first().difference)
        assertEquals(listOf(9 to 0, 9 to 1, 3 to 1), Apart(azul, 3, listOf(9, 9, 3)).dots.map { it.score to it.floor })
    }

    @Test
    @Covers("statistics / Nobody else knows it")
    fun `points out what hardly anybody else knows`() {
        val ratings = mapOf(1L to scores(anna to 9, bram to 9, cato to 5), 2L to scores(anna to 8, daan to 3), 3L to scores(anna to 9))
        assertEquals(listOf(coup, root), taste(ratings, games).of(anna).gems)
        assertEquals(emptyList(), taste(ratings + (3L to scores(anna to 7)) - 2L, games).of(anna).gems)
        assertEquals(emptyList(), taste(ratings - 2L, games).of(anna).gems, "only three people rate")
    }

    @Test
    @Covers("statistics / Milder")
    fun `compares with BoardGameGeek`() {
        val taste = taste(games.associate { it.id to scores(anna to 9) }, games)
        val bgg = mapOf(1 to 7.0, 2 to 8.5, 3 to 6.0)
        assertEquals(1.83, taste.of(anna, bgg).moreThanBgg!!, 0.01)
        assertNull(taste.of(anna, bgg - 1).moreThanBgg)
    }

    @Test
    @Covers("statistics / More of the same")
    fun `points to more of the favourite kind`() {
        val (dice, cards) = "Dice Rolling" to "Hand Management"
        val games = listOf(
            game(1, "Azul", kinds = setOf(dice)), game(2, "Root", kinds = setOf(dice)), game(3, "King of Tokyo", kinds = setOf(dice)), game(4, "Played", kinds = setOf(dice)),
            game(5, "Both", kinds = setOf(cards, dice)), game(6, "Uno", kinds = setOf(cards)), game(7, "Skip-Bo", kinds = setOf(cards)),
            game(8, "Yahtzee", kinds = setOf(dice)), game(9, "Qwixx", kinds = setOf(dice)),
        )
        val ratings = mapOf(1L to scores(anna to 9), 2L to scores(anna to 9), 6L to scores(anna to 2), 7L to scores(anna to 2), 8L to scores(anna to 9), 9L to scores(anna to 9))
        assertEquals(listOf("Both", "King of Tokyo"), taste(ratings, games, listOf(play(4, "2027-01-02", 1, anna))).of(anna).untried.map { it.name })
        assertEquals(emptyList(), taste(emptyMap(), games).of(anna).untried)
    }
}
