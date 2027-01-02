package be.jonathancasters.boardgames.nights

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import arrow.core.raise.ensureNotNull
import be.jonathancasters.boardgames.bgg.BggGame
import be.jonathancasters.boardgames.cleanLine
import be.jonathancasters.boardgames.cleanText
import be.jonathancasters.boardgames.optional
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.Person
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeParseException

enum class Answer { YES, MAYBE, NO }

/** Without an answer yet, that is null. */
data class Guest(val friend: Friend, val answer: Answer?)

data class NightDetails(val date: LocalDate, val time: LocalTime?, val place: String?, val note: String?, val guestIds: Set<Long>)

/** The game on BoardGameGeek that a guest means. */
data class LinkedGame(val bggId: Int, val name: String, val players: IntRange? = null, val playtime: IntRange? = null, val complexity: BigDecimal? = null) {
    constructor(found: BggGame) : this(found.id, found.name, found.players, found.playtime, found.complexity)

    val hasFacts get() = players != null || playtime != null || complexity != null
}

data class Brought(val by: Friend, val link: LinkedGame?)

/** The owner invites, so the owner is always there. */
data class GameNight(
    val id: Long,
    val date: LocalDate,
    val time: LocalTime?,
    val place: String?,
    val note: String?,
    val guests: List<Guest>,
    /** In the order in which the owner proposed them, with who voted. */
    val votes: Map<Long, Set<Long>>,
    /** What the owner decided to play. */
    val chosen: Set<Long> = emptySet(),
    /** Games on the list that are not from the shelf, with who brings them. */
    val brought: Map<Long, Brought> = emptyMap(),
) {
    val details get() = NightDetails(date, time, place, note, guests.map { it.friend.id }.toSet())

    /** Everyone who did not say no. */
    val expected: List<Friend> = guests.filter { it.answer != Answer.NO }.map { it.friend }

    fun isComing(friend: Friend) = expected.any { it.id == friend.id }

    fun isBroughtBy(person: Person, gameId: Long) = brought[gameId]?.by?.id == person.id

    val answers = guests.count { it.answer != null }

    fun answerOf(person: Person): Answer? = guests.find { it.friend.id == person.id }?.answer

    fun isOver(today: LocalDate) = date.isBefore(today)

    fun isFor(person: Person) = person is Owner || guests.any { it.friend.id == person.id }

    /** Who stays at home does not decide what the others play. */
    fun votesFor(gameId: Long): Set<Long> = votes[gameId].orEmpty() - guests.filter { it.answer == Answer.NO }.map { it.friend.id }.toSet()

    /** Most votes first, and then the best rated. What nobody voted for yet starts with the newest, so that it is seen. Who stays at home brings nothing. */
    fun ranked(ratingOf: (Long) -> Double?): List<Long> = votes.keys.reversed()
        .filter { game -> brought[game]?.let { isComing(it.by) } != false }
        .sortedWith(compareByDescending<Long> { votesFor(it).size }.thenByDescending { game -> if (votesFor(game).isEmpty()) null else ratingOf(game) })

    companion object {
        const val MOST_GAMES = 8
    }
}

/** A game night in the overview. It counts the games that are on the page of that night. */
class NightSummary(val night: GameNight, onShelf: Set<Long>) {
    private val listed = night.ranked { null }.filter { it in onShelf || it in night.brought }

    val onList = listed.size
    val chosen = listed.count { it in night.chosen }

    /** Who comes for sure is first, and who still has to answer is last. */
    val guests = night.guests.filter { it.answer != Answer.NO }.sortedWith(compareBy(nullsLast()) { it.answer })
}

enum class NightProblem { DATE_INVALID, IN_PAST, TIME_INVALID, PLACE_TOO_LONG, NOTE_TOO_LONG, NOBODY_INVITED }

data class NightForm(val date: String = "", val time: String = "", val place: String = "", val note: String = "", val guests: Set<Long> = emptySet()) {
    constructor(night: GameNight) :
        this(night.date.toString(), night.time?.toString().orEmpty(), night.place.orEmpty(), night.note.orEmpty(), night.guests.map { it.friend.id }.toSet())

    /** A night that is over can still be corrected, on its own day. */
    fun toDetails(friends: List<Friend>, today: LocalDate, current: GameNight?): Either<NightProblem, NightDetails> = either {
        val day = Either.catchOrThrow<DateTimeParseException, LocalDate> { LocalDate.parse(date) }.mapLeft { NightProblem.DATE_INVALID }.bind()
        ensure(day == current?.date || !day.isBefore(today)) { NightProblem.IN_PAST }
        ensure(day.isBefore(today.plusYears(5))) { NightProblem.DATE_INVALID }
        val start = optional(time, NightProblem.TIME_INVALID) { Either.catchOrThrow<DateTimeParseException, LocalTime> { LocalTime.parse(it).withSecond(0).withNano(0) }.getOrNull() }
        val where = place.cleanLine()
        ensure(where.length <= 50) { NightProblem.PLACE_TOO_LONG }
        val more = note.cleanText().takeUnless { it.cleanLine().isEmpty() }
        ensure((more?.length ?: 0) <= 300) { NightProblem.NOTE_TOO_LONG }
        val invited = friends.map { it.id }.filter { it in guests }.toSet()
        ensure(invited.isNotEmpty()) { NightProblem.NOBODY_INVITED }
        NightDetails(day, start, where.ifEmpty { null }, more, invited)
    }
}
