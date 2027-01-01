package be.jonathancasters.boardgames.plays

import kotlin.math.roundToInt

/** How long games take in this group. The first play of a game does not count, because everybody is still learning it then. */
class Playtimes(plays: List<Play>) {
    private val measured: Map<Long, Map<Int, List<Int>>> = plays.groupBy { it.gameId }.mapValues { (_, ofGame) ->
        ofGame.sortedWith(compareBy({ it.details.date }, { it.id })).drop(1)
            .filter { it.details.playerIds.isNotEmpty() }
            .mapNotNull { play -> play.details.minutes?.let { play.details.playerIds.size to (it / play.details.times).coerceAtLeast(1) } }
            .groupBy({ it.first }, { it.second })
    }

    /** From the fastest to the slowest. Null when this was never measured with so many players. */
    fun of(gameId: Long, players: Int): IntRange? = measured[gameId]?.get(players)?.let { it.min()..it.max() }

    /** The average for each number of players. */
    fun averages(gameId: Long): Map<Int, Int> = measured[gameId].orEmpty().mapValues { (_, minutes) -> minutes.average().roundToInt() }.toSortedMap()
}
