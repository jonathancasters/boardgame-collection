package be.jonathancasters.boardgames.loans

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import arrow.core.raise.ensureNotNull
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.NameProblem
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.people.PersonName
import java.time.LocalDate
import java.time.format.DateTimeParseException

sealed interface Borrower {
    val name: String
}

data class KnownBorrower(val friend: Friend) : Borrower {
    override val name get() = friend.name
}

/** Someone who is not in the app. */
data class OtherBorrower(val typed: PersonName) : Borrower {
    override val name get() = typed.text
}

/** Its expansions go along. */
data class Loan(val gameId: Long, val borrower: Borrower, val since: LocalDate) {
    fun isTo(person: Person) = borrower is KnownBorrower && borrower.friend.id == person.id
}

enum class LoanProblem { BORROWER_MISSING, BORROWER_TOO_LONG, DATE_INVALID, IN_FUTURE }

data class LoanForm(val person: Long? = null, val name: String = "", val date: String = "") {
    constructor(loan: Loan) :
        this((loan.borrower as? KnownBorrower)?.friend?.id, (loan.borrower as? OtherBorrower)?.name.orEmpty(), loan.since.toString())

    /** A typed name wins, because a chosen person cannot be unchosen. */
    fun toLoan(gameId: Long, friends: List<Friend>, today: LocalDate): Either<LoanProblem, Loan> = either {
        val borrower = PersonName.of(name).fold(
            { problem ->
                ensure(problem == NameProblem.MISSING) { LoanProblem.BORROWER_TOO_LONG }
                KnownBorrower(ensureNotNull(friends.find { it.id == person }) { LoanProblem.BORROWER_MISSING })
            },
            { typed -> friends.find { it.name.equals(typed.text, ignoreCase = true) }?.let(::KnownBorrower) ?: OtherBorrower(typed) },
        )
        val since = Either.catchOrThrow<DateTimeParseException, LocalDate> { LocalDate.parse(date) }.mapLeft { LoanProblem.DATE_INVALID }.bind()
        ensure(since.year >= 2000) { LoanProblem.DATE_INVALID }
        ensure(!since.isAfter(today)) { LoanProblem.IN_FUTURE }
        Loan(gameId, borrower, since)
    }
}
