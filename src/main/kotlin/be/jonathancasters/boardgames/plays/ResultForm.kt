package be.jonathancasters.boardgames.plays

import arrow.core.Either
import arrow.core.raise.Raise
import arrow.core.raise.either
import arrow.core.raise.ensure
import be.jonathancasters.boardgames.optional

/** How a play ended, with what the owner told about it. */
data class Ended(val result: PlayResult?, val others: Int, /** Null when nobody said it yet. */ val lowestWins: Boolean?)

/** Who won, as it was typed. The places and points are per player. */
data class ResultForm(
    val together: Boolean = false,
    val winners: Set<Long> = emptySet(),
    val places: Map<Long, String> = emptyMap(),
    val points: Map<Long, String> = emptyMap(),
    val others: String = "",
    val otherWon: Boolean = false,
    /** Which points are the best. Empty until somebody said it. */
    val lowestWins: Boolean? = null,
    val ending: Ending? = null,
    val sharedPoints: String = "",
) {
    val hasPlaces get() = places.values.any { it.isNotBlank() }
    val hasPoints get() = points.values.any { it.isNotBlank() }

    /** Nothing filled in is no result. */
    fun toEnded(play: Play, wasLowest: Boolean?): Either<ResultProblem, Ended> = either {
        if (together) Ended(toTogether(), play.others, wasLowest) else toCompeted(play, wasLowest)
    }

    private fun Raise<ResultProblem>.toTogether(): Together? {
        val points = pointsFrom(sharedPoints)
        return (ending ?: Ending.SCORED.takeIf { points != null })?.let { Together(it, points) }
    }

    private fun Raise<ResultProblem>.toCompeted(play: Play, wasLowest: Boolean?): Ended {
        val before = play.result as? Competed
        val typedOthers = optional(others, ResultProblem.OTHERS_INVALID) { text -> text.trim().toIntOrNull()?.takeIf { it in OTHERS } } ?: 0
        val othersThere = if (otherWon) maxOf(1, typedOthers) else typedOthers
        val othersWon = if (otherWon) (before?.othersWon ?: 0).coerceIn(1, othersThere) else 0
        val hasSameWinners = before != null && before.winners == winners && before.othersWon == othersWon
        val scores = play.details.playerIds.associateWith { pointsFrom(points[it].orEmpty()) }
        val pointsDecide = othersThere == 0 && scores.values.all { it != null }
        val standings = scores.mapValues { (player, score) ->
            val typed = optional(places[player].orEmpty(), ResultProblem.PLACE_INVALID) { text -> text.trim().toIntOrNull()?.takeIf { it in PLACES } }
            val place = if (player in winners) 1 else typed
            val followed = before?.standings[player]?.takeUnless { it.isGiven }?.place
            val isGiven = place != null && (place != followed || (place == 1 && !(hasSameWinners && pointsDecide)))
            Standing(place, score, isGiven)
        }
        if (!otherWon && standings.values.all { it == Standing() }) return Ended(null, othersThere, wasLowest)
        ensure(standings.size + othersThere > 1) { ResultProblem.ALONE }
        val isLowest = lowestWins ?: wasLowest
        ensure(isLowest != null || standings.values.all { it.points == null }) { ResultProblem.BEST_UNKNOWN }
        return Ended(Ranking(isLowest == true).rank(Competed(standings, othersWon), othersThere).bind(), othersThere, isLowest)
    }

    private fun Raise<ResultProblem>.pointsFrom(typed: String): Int? =
        optional(typed, ResultProblem.POINTS_INVALID) { text -> text.trim().replace('−', '-').toIntOrNull()?.takeIf { it in POINTS } }

    companion object {
        private val OTHERS = 0..20
        private val PLACES = 1..40
        private val POINTS = -9_999_999..9_999_999

        fun of(play: Play, together: Boolean, lowestWins: Boolean?, others: Int): ResultForm {
            val competed = play.result as? Competed
            val shared = play.result as? Together
            return ResultForm(
                together = together,
                winners = competed?.winners.orEmpty(),
                places = competed?.standings.orEmpty().mapValues { (_, standing) -> standing.place?.takeIf { it > 1 }?.toString().orEmpty() },
                points = competed?.standings.orEmpty().mapValues { (_, standing) -> standing.points?.toString().orEmpty() },
                others = others.toString(),
                otherWon = competed != null && competed.othersWon > 0,
                lowestWins = lowestWins,
                ending = shared?.ending,
                sharedPoints = shared?.points?.toString().orEmpty(),
            )
        }
    }
}
