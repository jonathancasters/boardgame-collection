package be.jonathancasters.boardgames.plays

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure

/** How a play ended. A play that nobody won has no result. */
sealed interface PlayResult {
    val isTogether get() = this is Together
}

/** Against each other. The first place won, and more than one person can have it. */
data class Competed(val standings: Map<Long, Standing>, val othersWon: Int = 0) : PlayResult {
    val winners: Set<Long> = standings.filterValues { it.place == 1 }.keys

    /** The first one first, with who has no place at the end. */
    val inOrder: List<Map.Entry<Long, Standing>> get() = standings.entries.sortedWith(compareBy(nullsLast()) { it.value.place })

    val hasAllPoints get() = standings.isNotEmpty() && standings.values.all { it.points != null }

    /** Then the lowest score is the best one in this game. */
    val isWonByLowest get() = hasAllPoints && winners.isNotEmpty() && standings.filterKeys { it !in winners }.values.let { rest -> rest.isNotEmpty() && rest.all { it.points!! > winners.maxOf { winner -> standings.getValue(winner).points!! } } }
}

data class Standing(val place: Int? = null, val points: Int? = null)

/** Against the game. */
data class Together(val ending: Ending, val points: Int? = null) : PlayResult

enum class Ending { WON, LOST, SCORED }

enum class ResultProblem { NO_WINNER, ALONE, PLACE_INVALID, POINTS_INVALID, OTHERS_INVALID }

/** What is left of it after a correction of who played. */
fun PlayResult.among(players: Set<Long>, others: Int): PlayResult? = when (this) {
    is Together -> this
    is Competed -> copy(standings = players.associateWith { standings[it] ?: Standing() })
        .takeIf { (it.winners.isNotEmpty() || othersWon > 0) && players.size + others > 1 }
}

/** Makes places from scores. What the owner said goes first, and the scores fill in the rest. */
class Ranking(private val lowestWins: Boolean) {
    private val byPoints: Comparator<Standing> = compareBy<Standing> { it.points }.let { if (lowestWins) it else it.reversed() }

    fun rank(typed: Competed): Either<ResultProblem, Competed> = either {
        val crowned = if (typed.winners.isEmpty() && typed.othersWon == 0) typed.crownBest() else typed
        ensure(crowned.winners.isNotEmpty() || crowned.othersWon > 0) { ResultProblem.NO_WINNER }
        if (crowned.hasAllPoints) crowned.fillIn() else crowned
    }

    /** Places that only followed from the scores follow them again when something is corrected. */
    fun rankAgain(typed: Competed, before: Competed, wasLowest: Boolean): Either<ResultProblem, Competed> {
        fun followsFrom(given: Competed) = Ranking(wasLowest).rank(given).getOrNull() == before
        val crownsStay = typed.winners != before.winners || typed.othersWon != before.othersWon || !followsFrom(before.withoutPlaces { _, _ -> true })
        val placesStay = !followsFrom(before.withoutPlaces { _, place -> place > 1 })
        return rank(typed.withoutPlaces { player, place -> place == before.standings[player]?.place && !(if (place == 1) crownsStay else placesStay) })
    }

    private fun Competed.crownBest(): Competed {
        if (!hasAllPoints) return this
        val best = standings.values.minWith(byPoints).points
        return copy(standings = standings.mapValues { (_, standing) -> if (standing.points == best) standing.copy(place = 1) else standing })
    }

    private fun Competed.fillIn(): Competed {
        val rest = standings.values.filter { it.place != 1 }
        fun placeOf(standing: Standing) = winners.size + othersWon + rest.count { byPoints.compare(it, standing) < 0 } + 1
        return copy(standings = standings.mapValues { (_, standing) -> standing.copy(place = standing.place ?: placeOf(standing)) })
    }

    private fun Competed.withoutPlaces(isGone: (Long, Int) -> Boolean) =
        copy(standings = standings.mapValues { (player, standing) -> if (standing.place != null && isGone(player, standing.place)) standing.copy(place = null) else standing })
}
