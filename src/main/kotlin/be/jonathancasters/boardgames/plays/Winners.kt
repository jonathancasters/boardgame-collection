package be.jonathancasters.boardgames.plays

import java.time.LocalDate

/** What a group did before, as if nobody else was there. A play counts when at least two of them played. */
fun List<Play>.among(group: Set<Long>): List<Play> = mapNotNull { play ->
    val present = play.details.playerIds.intersect(group)
    val result = play.result.let { if (it is Competed) Competed(it.standings.filterKeys(present::contains)) else it }
    play.copy(details = play.details.copy(playerIds = present), result = result).takeIf { present.size >= 2 }
}

/** Who won, out of some plays of one game. Playing alone is no win over other people. */
class Winners(plays: List<Play>, private val lowestWins: Boolean) {
    data class Won(val people: Set<Long>, val others: Boolean, val date: LocalDate)

    data class Champions(val people: Set<Long>, val times: Int, val of: Int)

    data class Beaten(val times: Int, val of: Int)

    /** With who won with it. Nobody is named when everyone played together. */
    data class BestScore(val points: Int, val people: Set<Long>, val date: LocalDate, val expansionIds: Set<Long>)

    private val newestFirst = plays.filter { it.result != null && it.tableSize > 1 }.sortedWith(compareByDescending<Play> { it.details.date }.thenByDescending { it.id })
    private val competed = newestFirst.mapNotNull { play -> (play.result as? Competed)?.let { play to it } }

    val last: Won? = competed.firstOrNull { (_, result) -> result.winners.isNotEmpty() || result.othersWon > 0 }?.let { (play, result) -> Won(result.winners, result.othersWon > 0, play.details.date) }

    /** With less to go on, luck decides who this is. */
    val champions: Champions? = competed.takeIf { it.size >= 3 }?.flatMap { it.second.winners }?.groupingBy { it }?.eachCount().orEmpty().let { wins ->
        val most = wins.values.maxOrNull() ?: 0
        Champions(wins.filterValues { it == most }.keys, most, competed.size).takeIf { most >= 2 && it.people.size <= 2 }
    }

    val beaten: Beaten? = newestFirst.mapNotNull { (it.result as? Together)?.ending }.filter { it != Ending.SCORED }
        .takeIf { it.isNotEmpty() }?.let { endings -> Beaten(endings.count { it == Ending.WON }, endings.size) }

    /** Points of everyone together are something else, so the last ones decide which count. Of who lost with more, we say nothing. */
    val best: BestScore? = newestFirst.filter { pointsOf(it.result) != null }.let { scored ->
        val comparable = scored.filter { it.result?.isTogether == scored.first().result?.isTogether }.reversed()
        val first = if (lowestWins) comparable.minByOrNull { pointsOf(it.result)!! } else comparable.maxByOrNull { pointsOf(it.result)!! }
        first?.let { play ->
            val points = pointsOf(play.result)!!
            val people = (play.result as? Competed)?.let { result -> result.winners.filter { result.standings.getValue(it).points == points } }
            BestScore(points, people.orEmpty().toSet(), play.details.date, play.details.expansionIds)
        }
    }

    val isEmpty = newestFirst.isEmpty()

    private fun pointsOf(result: PlayResult?): Int? = when (result) {
        is Competed -> result.winners.mapNotNull { result.standings.getValue(it).points }.let { if (lowestWins) it.minOrNull() else it.maxOrNull() }
        is Together -> result.points.takeIf { result.ending != Ending.LOST }
        null -> null
    }
}
