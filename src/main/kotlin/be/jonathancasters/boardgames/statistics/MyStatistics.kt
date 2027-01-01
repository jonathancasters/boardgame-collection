package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.ComplexityLevel
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.Play
import be.jonathancasters.boardgames.ratings.GameRatings
import kotlin.math.abs

private const val GAMES_FOR_A_FAVOURITE = 2
private const val GOOD_ENOUGH_TO_SUGGEST = 8
private const val LONGEST_LIST = 5

/** With fewer people who rate, every game is a secret. */
private const val RATERS_FOR_A_GEM = 4
private const val GAMES_TO_COMPARE = 3

data class Favourite<T>(val of: T, val average: Double)

/** Someone else, seen from one person. */
data class Compared(val person: Person, val match: TasteMatch)

/** Guesses come last, because they say little. */
fun compared(with: Person, matches: List<TasteMatch>): List<Compared> =
    matches.mapNotNull { match -> match.otherThan(with)?.let { Compared(it, match) } }.sortedBy { !it.match.isCertain }

/** One game, by this person and by the people on BoardGameGeek. */
data class Against(val game: Game, val mine: Int, val theirs: Double) {
    val difference get() = mine - theirs
}

data class Suggestion(val game: Game, val from: Person, val score: Int)

/** What ratings and plays say about one person. It holds nothing that only the owner may know. */
class MyStatistics(me: Person, games: List<Game>, plays: List<Play>, ratings: Map<Long, GameRatings>, matches: List<TasteMatch>, bggScores: Map<Int, Double> = emptyMap()) {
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

    /** Loved, and at most one other person gave a score. */
    val gems: List<Game> = if (ratings.values.flatMap { it.all }.distinctBy { it.person.id }.size < RATERS_FOR_A_GEM) emptyList() else scores.entries
        .filter { (game, score) -> score >= GOOD_ENOUGH_TO_SUGGEST && ratings.getValue(game.id).all.size <= 2 }
        .sortedWith(compareByDescending<Map.Entry<Game, Int>> { it.value }.thenBy { it.key.name }).map { it.key }.take(LONGEST_LIST)

    private val against: List<Against> = scores.mapNotNull { (game, score) -> bggScores[game.details.bggId]?.let { Against(game, score, it) } }

    /** In points, above zero when this person gives more. Null while there is too little to compare. */
    val moreThanBgg: Double? = if (against.size < GAMES_TO_COMPARE) null else against.map { it.difference }.average()
    val farthestFromBgg: List<Against> = if (moreThanBgg == null) emptyList() else against.filter { abs(it.difference) >= 1 }.sortedByDescending { abs(it.difference) }.take(GAMES_TO_COMPARE)

    /** With the mechanic that this person scores highest. */
    val untried: List<Game> = mechanic?.let { (favourite) -> games.filter { favourite in it.details.allMechanicIds } }.orEmpty()
        .filter { game -> game !in scores && mostPlayed.none { it.of == game } && suggestions.none { it.game == game } }.sortedBy { it.name }.take(LONGEST_LIST)

    private fun <T : Any> favourite(kindOf: (Game) -> T?): Favourite<T>? = scores.entries
        .mapNotNull { (game, score) -> kindOf(game)?.let { it to score } }
        .groupBy({ it.first }, { it.second })
        .filterValues { it.size >= GAMES_FOR_A_FAVOURITE }
        .map { (kind, scores) -> Favourite(kind, scores.average()) }
        .maxByOrNull { it.average }
}
