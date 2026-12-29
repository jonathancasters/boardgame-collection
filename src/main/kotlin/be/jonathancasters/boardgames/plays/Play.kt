package be.jonathancasters.boardgames.plays

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import arrow.core.raise.ensureNotNull
import be.jonathancasters.boardgames.AppSettings
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeParseException

/** What one group of people played of one game on one day. */
data class PlayDetails(
    val date: LocalDate,
    val times: Int = 1,
    val expansionIds: Set<Long> = emptySet(),
    val playerIds: Set<Long> = emptySet(),
)

data class Play(val id: Long, val gameId: Long, val details: PlayDetails)

data class PlaySummary(val count: Int, val last: LocalDate)

enum class PlayProblem { DATE_INVALID, TOO_EARLY, IN_FUTURE, TIMES_INVALID }

@Component
class PlayCalendar(private val clock: Clock, private val settings: AppSettings) {
    val start: LocalDate get() = settings.playsCountFrom

    fun today(): LocalDate = LocalDate.ofInstant(clock.instant(), ZoneId.of("Europe/Brussels"))

    fun hasStarted() = !today().isBefore(start)

    fun check(date: LocalDate): Either<PlayProblem, LocalDate> = either {
        ensure(!date.isBefore(start)) { PlayProblem.TOO_EARLY }
        ensure(!date.isAfter(today())) { PlayProblem.IN_FUTURE }
        date
    }
}

data class PlayForm(
    val date: String = "",
    val times: String = "1",
    val expansions: Set<Long> = emptySet(),
    val players: Set<Long> = emptySet(),
) {
    constructor(details: PlayDetails) :
        this(details.date.toString(), details.times.toString(), details.expansionIds, details.playerIds)

    fun toDetails(calendar: PlayCalendar): Either<PlayProblem, PlayDetails> = either {
        val typedDate = Either.catchOrThrow<DateTimeParseException, LocalDate> { LocalDate.parse(date) }
            .mapLeft { PlayProblem.DATE_INVALID }.bind()
        val number = ensureNotNull(times.trim().toIntOrNull()?.takeIf { it in 1..20 }) { PlayProblem.TIMES_INVALID }
        PlayDetails(calendar.check(typedDate).bind(), number, expansions, players)
    }
}
