package be.jonathancasters.boardgames.plays

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensureNotNull
import java.time.LocalDate
import java.time.format.DateTimeParseException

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
        val number = ensureNotNull(times.trim().toIntOrNull()?.takeIf { it in PlayDetails.TIMES }) { PlayProblem.TIMES_INVALID }
        PlayDetails(calendar.check(typedDate).bind(), number, expansions, players)
    }
}
