package be.jonathancasters.boardgames.nights

import be.jonathancasters.boardgames.games.Game
import java.time.LocalTime
import kotlin.math.roundToInt

/** For each game, to put it on the table and explain it. */
private const val MINUTES_TO_START = 15
private const val QUARTER = 15
private const val MINUTES_IN_A_DAY = 24 * 60

/** From when everything goes fast to when everything takes long. Games without a playtime are not counted. */
data class EveningLength(val shortest: Int, val longest: Int) {
    /** Null when it takes a day or longer, because a time alone says nothing then. */
    fun endsBetween(start: LocalTime): Pair<LocalTime, LocalTime>? = if (longest >= MINUTES_IN_A_DAY) null else start.plusMinutes(shortest.toLong()) to start.plusMinutes(longest.toLong())

    companion object {
        /** Null when nothing is known. */
        fun of(games: List<Game>): EveningLength? {
            val playtimes = games.mapNotNull { it.details.playtime }
            if (playtimes.isEmpty()) return null
            fun sum(minutesOf: (IntRange) -> Int) = playtimes.sumOf { minutesOf(it) + MINUTES_TO_START }.inQuarters()
            return EveningLength(sum { it.first }, sum { it.last })
        }

        private fun Int.inQuarters() = (this / QUARTER.toDouble()).roundToInt() * QUARTER
    }
}
