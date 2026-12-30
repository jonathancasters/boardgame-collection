package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.ComplexityLevel
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.Play
import be.jonathancasters.boardgames.ratings.GameRatings

private const val GAMES_FOR_A_FAVOURITE = 2
private const val GOOD_ENOUGH_TO_SUGGEST = 8
private const val LONGEST_LIST = 5

data class Favourite<T>(val of: T, val average: Double)

/** Someone else, seen from one person. */
data class Compared(val person: Person, val match: TasteMatch)

/** Guesses come last, because they say little. */
fun compared(with: Person, matches: List<TasteMatch>): List<Compared> =
    matches.mapNotNull { match -> match.otherThan(with)?.let { Compared(it, match) } }.sortedBy { !it.match.isCertain }

data class Suggestion(val game: Game, val from: Person, val score: Int)

/** What ratings and plays say about one person. It holds nothing that only the owner may know. */
class MyStatistics(me: Person, games: List<Game>, plays: List<Play>, ratings: Map<Long, GameRatings>, matches: List<TasteMatch>) {
    private val scores: Map<Game, Int> = games.mapNotNull { game -> ratings[game.id]?.of(me)?.let { game to it.score } }.toMap()

    val ratedGames = scores.size
    val highestScore: Int? = scores.values.maxOrNull()
    val favourites: List<Game> = scores.filterValues { it == highestScore }.keys.sortedBy { it.name }
    val mechanic: Favourite<Long>? = favourite { it.details.mechanicId }
    val level: Favourite<ComplexityLevel>? = favourite { it.level }

    val mostPlayed: List<Count<Game>> = games
        .map { game -> Count(game, plays.filter { it.gameId == game.id && me.id in it.details.playerIds }.sumOf { it.details.times }) }
        .filter { it.number > 0 }.sortedByDescending { it.number }
    val timesPlayed = mostPlayed.sumOf { it.number }

    val compared: List<Compared> = compared(me, matches)
    val closest: Compared? = compared.firstOrNull { it.match.isAlike && it.match.isCertain }

    val suggestions: List<Suggestion> = compared.filter { it.match.isAlike && it.match.isCertain }
        .flatMap { (person) -> games.mapNotNull { game -> ratings[game.id]?.of(person)?.let { Suggestion(game, person, it.score) } } }
        .filter { it.score >= GOOD_ENOUGH_TO_SUGGEST && it.game !in scores }
        .sortedByDescending { it.score }.distinctBy { it.game }.take(LONGEST_LIST)

    private fun <T : Any> favourite(kindOf: (Game) -> T?): Favourite<T>? = scores.entries
        .mapNotNull { (game, score) -> kindOf(game)?.let { it to score } }
        .groupBy({ it.first }, { it.second })
        .filterValues { it.size >= GAMES_FOR_A_FAVOURITE }
        .map { (kind, scores) -> Favourite(kind, scores.average()) }
        .maxByOrNull { it.average }
}
