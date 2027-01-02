package be.jonathancasters.boardgames.suggestions

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.ratings.GameRatings
import be.jonathancasters.boardgames.ratings.LOVED
import be.jonathancasters.boardgames.statistics.compareTaste
import kotlin.math.abs
import kotlin.math.pow

private const val USUAL_SCORE = 6.5
private const val USUAL_SCORES = 2
private const val WEIGHT_OF_ANYONE = 0.25

/** In points. People who differ this much on average say nothing about each other. */
private const val OPPOSITE_TASTE = 4.0

/** The main mechanic of one game is in the other one too. */
private fun shareMain(one: Game, other: Game) =
    one.details.mechanicId in other.details.allMechanicIds || other.details.mechanicId in one.details.allMechanicIds

/** Not at all is 0, and in everything that is known is 1. */
fun likeness(one: Game, other: Game): Double {
    val mechanic = when {
        one.details.mechanicId != null && one.details.mechanicId == other.details.mechanicId -> 0.5
        shareMain(one, other) -> 0.25
        one.details.allMechanicIds.any { it in other.details.allMechanicIds } -> 0.1
        else -> 0.0
    }
    val complexity = one.details.complexity?.let { a -> other.details.complexity?.let { b -> 0.3 * (1 - abs(a.toDouble() - b.toDouble()) / 2).coerceAtLeast(0.0) } } ?: 0.0
    val allTags = one.details.tagIds union other.details.tagIds
    val tags = if (allTags.isEmpty()) 0.0 else 0.2 * (one.details.tagIds intersect other.details.tagIds).size / allTags.size
    return mechanic + complexity + tags
}

/** A score that someone gave, or a guess of the score they would give. */
data class Expectation(val person: Person, val score: Double, val isGuess: Boolean)

/** The formula is explained in openspec, in the design of game-suggestions. */
class Expectations(games: List<Game>, private val ratings: Map<Long, GameRatings>) {
    private data class Evidence(val score: Double, val weight: Double)

    private val ratedGames = games.filter { !it.isExpansion && it.id in ratings }
    private val scores: Map<Long, List<Pair<Game, Int>>> = ratedGames
        .flatMap { game -> ratings.getValue(game.id).all.map { it.person.id to (game to it.opinion.score) } }
        .groupBy({ it.first }, { it.second })
    private val sameTaste: Map<Set<Long>, Double> = compareTaste(ratedGames.associateWith { ratings.getValue(it.id) })
        .associate { setOf(it.one.id, it.other.id) to certaintyOf(it.gamesInCommon) * (1 - it.difference / OPPOSITE_TASTE).coerceAtLeast(0.0) }

    fun of(person: Person, game: Game): Expectation =
        ratings[game.id]?.of(person)?.let { Expectation(person, it.score.toDouble(), isGuess = false) }
            ?: Expectation(person, guess(person, game), isGuess = true)

    /** The favourite that looks most like this game. */
    fun favouriteLike(game: Game, person: Person): Game? = scoresOf(person)
        .filter { (other, score) -> score >= LOVED && other.id != game.id && shareMain(game, other) && likeness(game, other) >= ALIKE }
        .maxByOrNull { (other, score) -> likeness(game, other) + score / 100.0 }?.first

    private fun guess(person: Person, game: Game): Double {
        val usual = usualScoreOf(person)
        val evidence = scoresOf(person).map { (other, score) -> Evidence(score.toDouble(), likeness(game, other).pow(2)) } +
            ratings[game.id]?.all.orEmpty().map { Evidence(usual + it.opinion.score - usualScoreOf(it.person), WEIGHT_OF_ANYONE + (sameTaste[setOf(person.id, it.person.id)] ?: 0.0)) } +
            Evidence(usual, 1.0)
        return (evidence.sumOf { it.score * it.weight } / evidence.sumOf { it.weight }).coerceIn(1.0, 10.0)
    }

    private fun usualScoreOf(person: Person): Double =
        scoresOf(person).let { (it.sumOf { (_, score) -> score } + USUAL_SCORES * USUAL_SCORE) / (it.size + USUAL_SCORES) }

    private fun scoresOf(person: Person) = scores[person.id].orEmpty()

    private fun certaintyOf(gamesInCommon: Int) = gamesInCommon.coerceAtMost(CERTAIN_GAMES) / CERTAIN_GAMES.toDouble()

    private companion object {
        const val CERTAIN_GAMES = 3
        const val ALIKE = 0.5
    }
}
