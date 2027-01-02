package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.plays.Play
import be.jonathancasters.boardgames.ratings.GameRatings

data class Count<T>(val of: T, val number: Int)

/** What the statistics are about: base games that are in the collection, and what was said and done with those. */
class Counted(allGames: List<Game>, playsAnywhere: List<Play>, allRatings: Map<Long, GameRatings>) {
    val games = allGames.filter { it.isOnShelf }
    val gamesById = games.associateBy { it.id }
    val plays = playsAnywhere.filter { it.gameId in gamesById }
    val ratings: Map<Game, GameRatings> = allRatings.filterKeys { it in gamesById }.mapKeys { gamesById.getValue(it.key) }

    /** Also of games that were sold since, but not of games that others own. */
    val playsOfOwnGames = allGames.map { it.id }.toSet().let { own -> playsAnywhere.filter { it.gameId in own } }
}

/** How often each game was played, the most played first. */
fun Counted.timesPerGame(plays: List<Play>): List<Count<Game>> = plays.groupBy { it.gameId }
    .mapNotNull { (id, ofGame) -> gamesById[id]?.let { Count(it, ofGame.sumOf { play -> play.details.times }) } }
    .sortedWith(compareByDescending<Count<Game>> { it.number }.thenBy { it.of.name.lowercase() })

private const val FEW = 5

/** With a few plays, or when all bars are equally long, the numbers alone say more. */
fun suitsBars(counts: List<Count<*>>): Boolean = counts.sumOf { it.number } >= FEW && counts.first().number > counts.last().number
