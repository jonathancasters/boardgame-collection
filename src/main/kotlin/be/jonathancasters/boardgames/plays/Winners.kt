package be.jonathancasters.boardgames.plays

import java.time.LocalDate

/** Who won, out of some plays of one game. */
class Winners(plays: List<Play>, lowestWins: Boolean) {
    data class Won(val people: Set<Long>, val others: Boolean, val date: LocalDate)

    data class Champions(val people: Set<Long>, val times: Int, val of: Int)

    data class Beaten(val times: Int, val of: Int)

    /** The people are those who won with it. Who did not win stays private. */
    data class BestScore(val points: Int, val people: Set<Long>, val date: LocalDate, val expansionIds: Set<Long>)

    private val newestFirst = plays.filter { it.result != null }.sortedWith(compareByDescending<Play> { it.details.date }.thenByDescending { it.id })
    private val competed = newestFirst.mapNotNull { play -> (play.result as? Competed)?.let { play to it } }

    val last: Won? = competed.firstOrNull()?.let { (play, result) -> Won(result.winners, result.othersWon > 0, play.details.date) }

    /** With less to go on, luck decides who this is. */
    val champions: Champions? = competed.takeIf { it.size >= 3 }?.flatMap { it.second.winners }?.groupingBy { it }?.eachCount().orEmpty().let { wins ->
        val most = wins.values.maxOrNull() ?: 0
        Champions(wins.filterValues { it == most }.keys, most, competed.size).takeIf { most >= 2 && it.people.size <= 2 }
    }

    val beaten: Beaten? = newestFirst.mapNotNull { (it.result as? Together)?.ending }.filter { it != Ending.SCORED }
        .takeIf { it.isNotEmpty() }?.let { endings -> Beaten(endings.count { it == Ending.WON }, endings.size) }

    /** Scores of everyone together are something else, so the last play decides which ones count. */
    val best: BestScore? = newestFirst.firstOrNull()?.let { last ->
        val scored = newestFirst.reversed().filter { it.result is Together == last.result is Together }.flatMap { play -> pointsOf(play.result).map { play to it } }
        val points = scored.map { it.second }.let { if (lowestWins) it.minOrNull() else it.maxOrNull() }
        scored.firstOrNull { it.second == points }?.let { (play, points) ->
            val winners = (play.result as? Competed)?.let { result -> result.winners.filter { result.standings.getValue(it).points == points } }
            BestScore(points, winners.orEmpty().toSet(), play.details.date, play.details.expansionIds)
        }
    }

    val isEmpty = newestFirst.isEmpty()

    private fun pointsOf(result: PlayResult?): List<Int> = when (result) {
        is Competed -> result.standings.values.mapNotNull { it.points }
        is Together -> listOfNotNull(result.points)
        null -> emptyList()
    }
}
