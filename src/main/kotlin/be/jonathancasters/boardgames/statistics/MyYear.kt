package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.people.Person
import java.time.LocalDate

private const val LONGEST_LIST = 5

/** With fewer plays, a chart says less than the words next to it. */
private const val PLAYS_FOR_A_CHART = 5

/** What one person played in one year. */
class MyYear private constructor(counted: Counted, me: Person, val year: Int, val years: List<Int>, today: LocalDate, firstYear: Int) {
    private val mine = counted.plays.filter { it.includes(me) }
    private val plays = mine.filter { it.details.date.year == year }
    private val earlier = mine.filter { it.details.date.year < year }.map { it.gameId }.toSet()
    private val timesPerGame: List<Count<Game>> = counted.timesPerGame(plays)

    val timesPlayed = plays.sumOf { it.details.times }
    val differentGames = timesPerGame.size

    /** In the first year that plays were logged, every game would look new. */
    val newGames: Int? = if (year == firstYear) null else timesPerGame.count { it.of.id !in earlier }

    /** Of the plays that somebody timed. */
    val minutes = plays.sumOf { it.details.minutes ?: 0 }

    val mostPlayed = timesPerGame.take(LONGEST_LIST)
    val moreGames = timesPerGame.size - mostPlayed.size

    val hasBars = suitsBars(mostPlayed)
    val months: Months? = if (timesPlayed < PLAYS_FOR_A_CHART) null else Months(year, plays, today)

    companion object {
        /** Null when this person never played. */
        fun of(me: Person, counted: Counted, asked: Int?, today: LocalDate, firstYear: Int): MyYear? {
            val years = yearsOf(counted.plays.filter { it.includes(me) })
            return chosenYear(years, asked)?.let { MyYear(counted, me, it, years, today, firstYear) }
        }
    }
}
