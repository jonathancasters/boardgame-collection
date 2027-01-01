package be.jonathancasters.boardgames.plays

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import arrow.core.raise.ensureNotNull
import be.jonathancasters.boardgames.cleanLine
import be.jonathancasters.boardgames.optional
import java.time.LocalDate
import java.time.format.DateTimeParseException

data class PlayForm(
    val date: String = "",
    val times: String = "1",
    val expansions: Set<Long> = emptySet(),
    val players: Set<Long> = emptySet(),
    val place: String = "",
    /** Only typed when the play is logged without opening a game first. */
    val game: String = "",
    val minutes: String = "",
) {
    constructor(details: PlayDetails) :
        this(details.date.toString(), details.times.toString(), details.expansionIds, details.playerIds, details.place.orEmpty(), minutes = details.minutes?.toString().orEmpty())

    fun toDetails(calendar: PlayCalendar): Either<PlayProblem, PlayDetails> = either {
        val typedDate = Either.catchOrThrow<DateTimeParseException, LocalDate> { LocalDate.parse(date) }
            .mapLeft { PlayProblem.DATE_INVALID }.bind()
        val number = ensureNotNull(times.trim().toIntOrNull()?.takeIf { it in PlayDetails.TIMES }) { PlayProblem.TIMES_INVALID }
        val typedPlace = place.cleanLine()
        ensure(typedPlace.length <= 50) { PlayProblem.PLACE_TOO_LONG }
        val lasted = optional(minutes, PlayProblem.MINUTES_INVALID) { text -> text.trim().toIntOrNull()?.takeIf { it in PlayDetails.MINUTES } }
        PlayDetails(calendar.check(typedDate).bind(), number, expansions, players, typedPlace.ifEmpty { null }, lasted)
    }
}
