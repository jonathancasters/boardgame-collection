package be.jonathancasters.boardgames.plays

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.HomeCalendar
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.Person
import java.time.Instant
import java.time.LocalDate
import org.springframework.stereotype.Component

/** What one group of people played of one game on one day. */
data class PlayDetails(
    val date: LocalDate,
    val times: Int = 1,
    val expansionIds: Set<Long> = emptySet(),
    val playerIds: Set<Long> = emptySet(),
    /** Only the owner sees this. */
    val place: String? = null,
    /** All times together. */
    val minutes: Int? = null,
) {
    init { require(times in TIMES) }

    /** Of several plays in one, nobody knows which one was won. Without players, nobody can have won. */
    val canHaveResult get() = times == 1 && playerIds.isNotEmpty()

    companion object {
        val TIMES = 1..20
        val MINUTES = 1..24 * 60
    }
}

data class Play(val id: Long, val gameId: Long, val details: PlayDetails, val photoAddedAt: Instant? = null, val wasWithoutOwner: Boolean = false, /** People who are not in the app. */ val others: Int = 0, val result: PlayResult? = null) {

    /** Everyone who played, as far as the owner said. */
    val tableSize get() = details.playerIds.size + others

    /** Changes with the photo, because phones keep pictures for a while. */
    val photoAddress get() = photoAddedAt?.let { "/plays/$id/photo?v=${it.toEpochMilli()}" }

    /** A play without players was logged by the owner, without saying who played. Unless all who played were removed. */
    fun includes(person: Person) = person.id in details.playerIds || (details.playerIds.isEmpty() && !wasWithoutOwner && person is Owner)
}

data class PlaySummary(val count: Int, val last: LocalDate)

enum class PlayProblem { GAME_MISSING, GAME_TOO_LONG, GAME_WITHOUT_NAME, PLACE_TOO_LONG, DATE_INVALID, TOO_EARLY, IN_FUTURE, TIMES_INVALID, TIMES_WITH_RESULT, MINUTES_INVALID, PHOTO_UNREADABLE }

@Component
class PlayCalendar(private val home: HomeCalendar, private val settings: AppSettings) {
    val start: LocalDate get() = settings.playsCountFrom

    fun today(): LocalDate = home.today()

    fun hasStarted() = !today().isBefore(start)

    fun check(date: LocalDate): Either<PlayProblem, LocalDate> = either {
        ensure(!date.isBefore(start)) { PlayProblem.TOO_EARLY }
        ensure(!date.isAfter(today())) { PlayProblem.IN_FUTURE }
        date
    }
}
