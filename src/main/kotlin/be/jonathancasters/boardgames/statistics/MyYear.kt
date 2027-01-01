package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.Play
import java.time.LocalDate

/** What one person played this year. In a new year without plays, it is still about the year before. */
class MyYear private constructor(val year: Int, mine: List<Play>, firstYear: Int, games: Map<Long, Game>) {
    private val plays = mine.filter { it.details.date.year == year }
    private val earlier = mine.filter { it.details.date.year < year }.map { it.gameId }.toSet()

    val timesPlayed = plays.sumOf { it.details.times }
    val differentGames = plays.distinctBy { it.gameId }.size

    /** In the first year that plays were logged, every game would look new. */
    val newGames: Int? = if (year == firstYear) null else plays.map { it.gameId }.filterNot { it in earlier }.distinct().size

    /** Of the plays that somebody timed. */
    val minutes = plays.sumOf { it.details.minutes ?: 0 }

    private val timesPerGame = plays.groupBy { it.gameId }.mapValues { (_, ofGame) -> ofGame.sumOf { it.details.times } }
    val favourites: List<Game> = timesPerGame.filterValues { it > 1 && it == timesPerGame.values.max() }.keys.mapNotNull(games::get).sortedBy { it.name }

    companion object {
        fun of(me: Person, games: List<Game>, plays: List<Play>, today: LocalDate, firstYear: Int): MyYear? {
            val mine = plays.filter { me.id in it.details.playerIds }
            val year = listOf(today.year, today.year - 1).find { year -> mine.any { it.details.date.year == year } } ?: return null
            return MyYear(year, mine, firstYear, games.associateBy { it.id })
        }
    }
}
