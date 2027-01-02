package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.games.ComplexityLevel
import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.ratings.LOVED
import kotlin.math.abs

/** A game has one level, and many words. Of many words, one is easily the best by chance. */
private const val GAMES_FOR_A_LEVEL = 2
private const val GAMES_FOR_A_WORD = 4
private const val LEAD_OF_A_WORD = 0.5

/** As if somebody also gave this many games their usual score, so two lucky scores do not beat fifteen good ones. */
private const val USUAL_GAMES = 3
private const val LONGEST_LIST = 5

/** With fewer people who rate, every game is a secret. */
private const val RATERS_FOR_A_GEM = 4
private const val GAMES_TO_COMPARE = 3
private const val OTHERS_TO_COMPARE = 2

data class Favourite<T>(val of: T, val average: Double, val games: Int)

/** Someone else, seen from one person. */
data class Compared(val person: Person, val match: TasteMatch)

/** Guesses come last, because they say little. */
fun compared(with: Person, matches: List<TasteMatch>): List<Compared> =
    matches.mapNotNull { match -> match.otherThan(with)?.let { Compared(it, match) } }.sortedBy { !it.match.isCertain }

data class Suggestion(val game: Game, val from: Person, val score: Int)

/** One person against the others. They have no names here. */
data class Apart(val game: Game, val mine: Int, val others: List<Int>) {
    val othersAverage = others.average()
    val difference = mine - othersAverage

    /** Equal scores stand on top of each other, and on top of the score of this person. */
    val dots: List<Dot> = others.groupBy { it }.flatMap { (score, equal) -> equal.indices.map { Dot(score, it + if (score == mine) 1 else 0) } }
    val isStacked = dots.any { it.floor > 0 }

    data class Dot(val score: Int, val floor: Int)
}

/** What ratings and plays say about one person. It holds nothing that only the owner may know. */
class MyStatistics(me: Person, counted: Counted, matches: List<TasteMatch>, bggScores: Map<Int, Double> = emptyMap()) {
    private val ratings = counted.ratings
    private val scores: Map<Game, Int> = ratings.mapNotNull { (game, ofGame) -> ofGame.of(me)?.let { game to it.score } }.toMap()
    private val played = counted.plays.filter { it.includes(me) }.map { it.gameId }.toSet()

    val ratedGames = scores.size
    val highestScore: Int? = scores.values.maxOrNull()
    val favourites: List<Game> = scores.filterValues { it == highestScore }.keys.sortedBy { it.name.lowercase() }
    val category: Favourite<String>? = favourite(GAMES_FOR_A_WORD, LEAD_OF_A_WORD) { it.kinds.categories }
    val mechanism: Favourite<String>? = favourite(GAMES_FOR_A_WORD, LEAD_OF_A_WORD) { it.kinds.mechanisms }
    val level: Favourite<ComplexityLevel>? = favourite(GAMES_FOR_A_LEVEL) { setOfNotNull(it.level) }

    val compared: List<Compared> = compared(me, matches)
    val closest: Compared? = compared.firstOrNull { it.match.isAlike && it.match.isCertain }

    val suggestions: List<Suggestion> = compared.filter { it.match.isAlike && it.match.isCertain }
        .flatMap { (person) -> ratings.mapNotNull { (game, ofGame) -> ofGame.of(person)?.let { Suggestion(game, person, it.score) } } }
        .filter { it.score >= LOVED && it.game !in scores }
        .sortedByDescending { it.score }.distinctBy { it.game }.take(LONGEST_LIST)

    /** With the mechanism that this person scores highest. */
    val untried: List<Game> = mechanism?.let { (favourite) -> counted.games.filter { favourite in it.kinds.mechanisms } }.orEmpty()
        .filter { game -> game !in scores && game.id !in played && suggestions.none { it.game == game } }.sortedBy { it.name.lowercase() }.take(LONGEST_LIST)

    val standsApart: List<Apart> = scores.map { (game, score) -> Apart(game, score, ratings.getValue(game).all.filter { it.person.id != me.id }.map { it.opinion.score }.sorted()) }
        .filter { it.others.size >= OTHERS_TO_COMPARE && abs(it.difference) >= 1 }.sortedByDescending { abs(it.difference) }.take(LONGEST_LIST)

    /** Loved, and at most one other person gave a score. */
    val gems: List<Game> = if (ratings.values.flatMap { it.all }.distinctBy { it.person.id }.size < RATERS_FOR_A_GEM) emptyList() else scores.entries
        .filter { (game, score) -> score >= LOVED && ratings.getValue(game).all.size <= 2 }
        .sortedWith(compareByDescending<Map.Entry<Game, Int>> { it.value }.thenBy { it.key.name.lowercase() }).map { it.key }.take(LONGEST_LIST)

    /** In points, above zero when this person gives more. Null while there is too little to compare. */
    val moreThanBgg: Double? = scores.mapNotNull { (game, score) -> bggScores[game.details.bggId]?.let { score - it } }.takeIf { it.size >= GAMES_TO_COMPARE }?.average()

    /** Null when nothing stands out: with one kind to choose from, or when the best kind scores no better than all games. */
    private fun <T : Comparable<T>> favourite(gamesNeeded: Int, lead: Double = 0.0, kindsOf: (Game) -> Set<T>): Favourite<T>? {
        val usual = scores.values.average()
        val kinds = scores.entries.flatMap { (game, score) -> kindsOf(game).map { it to score } }.groupBy({ it.first }, { it.second }).filterValues { it.size >= gamesNeeded }
        if (scores.keys.flatMap(kindsOf).distinct().size < 2) return null
        fun certain(ofKind: List<Int>) = (ofKind.sum() + USUAL_GAMES * usual) / (ofKind.size + USUAL_GAMES)
        return kinds.entries.filter { (_, ofKind) -> ofKind.average() > usual && certain(ofKind) >= usual + lead }
            .minWithOrNull(compareByDescending<Map.Entry<T, List<Int>>> { certain(it.value) }.thenByDescending { it.value.size }.thenBy { it.key })
            ?.let { (kind, ofKind) -> Favourite(kind, ofKind.average(), ofKind.size) }
    }
}
