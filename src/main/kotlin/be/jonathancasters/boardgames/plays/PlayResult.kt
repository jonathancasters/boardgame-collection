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
}

/** A place that was not given by the owner followed from the points. */
data class Standing(val place: Int? = null, val points: Int? = null, val isGiven: Boolean = false)

/** Against the game. The points are those of everyone together. */
data class Together(val ending: Ending, val points: Int? = null) : PlayResult

enum class Ending { WON, LOST, SCORED }

enum class ResultProblem { NO_WINNER, ALONE, BEST_UNKNOWN, PLACE_INVALID, POINTS_INVALID, OTHERS_INVALID }

/** Makes places from points. What the owner gave goes first, and the points fill in the rest. */
class Ranking(private val lowestWins: Boolean) {

    /** The others are not in the app, so nobody knows their points. */
    fun rank(competed: Competed, others: Int): Either<ResultProblem, Competed> = either {
        val given = competed.copy(standings = competed.standings.mapValues { (_, standing) -> if (standing.isGiven) standing else standing.copy(place = null) })
        val hasAllPoints = given.standings.values.all { it.points != null }
        val crowned = if (given.winners.isEmpty() && given.othersWon == 0 && others == 0 && hasAllPoints) given.crownBest() else given
        ensure(crowned.winners.isNotEmpty() || crowned.othersWon > 0) { ResultProblem.NO_WINNER }
        if (hasAllPoints && others == given.othersWon) crowned.fillIn() else crowned
    }

    /** After a correction of who played. Who stays moves up. Null when nobody won any more. */
    fun among(players: Set<Long>, competed: Competed, others: Int): Competed? {
        val gone = competed.standings.filterKeys { it !in players }.values.mapNotNull { it.place }
        val left = competed.copy(
            standings = players.associateWith { player ->
                val standing = competed.standings[player] ?: Standing()
                standing.copy(place = standing.place?.let { place -> place - gone.count { it < place } })
            },
        )
        return (rank(left, others).getOrNull() ?: left).takeIf { (it.winners.isNotEmpty() || it.othersWon > 0) && players.size + others > 1 }
    }

    private fun Competed.crownBest(): Competed {
        val best = standings.values.minWithOrNull(byPoints)?.points
        return copy(standings = standings.mapValues { (_, standing) -> if (standing.points == best) standing.copy(place = 1) else standing })
    }

    /** Who shares a place takes as many places as there are of them. */
    private fun Competed.fillIn(): Competed {
        val taken = standings.values.filter { it.place != null }.groupingBy { it.place!! }.eachCount().flatMap { (place, count) -> place until place + count }.toSet() + (1..othersWon + winners.size)
        val free = generateSequence(1) { it + 1 }.filter { it !in taken }.iterator()
        val placeOf = standings.values.filter { it.place == null }.sortedWith(byPoints).groupBy { it.points }.mapValues { (_, same) -> same.map { free.next() }.first() }
        return copy(standings = standings.mapValues { (_, standing) -> standing.copy(place = standing.place ?: placeOf.getValue(standing.points)) })
    }

    private val byPoints: Comparator<Standing> = compareBy<Standing> { it.points }.let { if (lowestWins) it else it.reversed() }
}
