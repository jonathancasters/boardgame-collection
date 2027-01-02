package be.jonathancasters.boardgames.ratings

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import arrow.core.raise.ensureNotNull
import be.jonathancasters.boardgames.cleanText
import be.jonathancasters.boardgames.games.ComplexityLevel
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.Person
import java.math.BigDecimal
import java.math.RoundingMode

const val MAX_COMMENT_LENGTH = 1000

/** Who gives this or more would love to play it again. */
const val LOVED = 8

data class Opinion(val score: Int, val comment: String?, val felt: ComplexityLevel? = null) {
    val isLoved get() = score >= LOVED
}

data class Rating(val person: Person, val opinion: Opinion)

enum class RatingProblem { SCORE_MISSING, SCORE_INVALID, COMMENT_TOO_LONG }

data class RatingForm(val score: String = "", val comment: String = "", val felt: ComplexityLevel? = null) {

    fun toOpinion(): Either<RatingProblem, Opinion> = either {
        ensure(score.isNotBlank()) { RatingProblem.SCORE_MISSING }
        val number = ensureNotNull(score.toIntOrNull()?.takeIf { it in 1..10 }) { RatingProblem.SCORE_INVALID }
        val text = comment.cleanText()
        ensure(text.length <= MAX_COMMENT_LENGTH) { RatingProblem.COMMENT_TOO_LONG }
        Opinion(number, text.ifEmpty { null }, felt)
    }
}

/** All ratings of one game. The owner's rating stands on its own and never counts in the average. */
data class GameRatings(val all: List<Rating> = emptyList()) {
    val owner: Opinion? = all.find { it.person is Owner }?.opinion
    val friends: List<Rating> = all.filter { it.person is Friend }

    val friendsAverage: BigDecimal? =
        if (friends.isEmpty()) null
        else friends.sumOf { it.opinion.score }.toBigDecimal().divide(friends.size.toBigDecimal(), 10, RoundingMode.HALF_UP)

    /** Of everyone together, to compare games with each other. */
    val average: Double? = if (all.isEmpty()) null else all.map { it.opinion.score }.average()

    fun of(person: Person): Opinion? = all.find { it.person.id == person.id }?.opinion
}
