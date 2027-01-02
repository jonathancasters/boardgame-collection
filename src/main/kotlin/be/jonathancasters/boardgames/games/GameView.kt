package be.jonathancasters.boardgames.games

import be.jonathancasters.boardgames.bgg.BggOpinions
import be.jonathancasters.boardgames.bgg.GameCovers
import be.jonathancasters.boardgames.bgg.PlayersPoll
import be.jonathancasters.boardgames.bgg.bggAddress
import be.jonathancasters.boardgames.loans.Loan
import be.jonathancasters.boardgames.loans.Loans
import be.jonathancasters.boardgames.people.Initials
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.PlaySummary
import be.jonathancasters.boardgames.plays.Plays
import be.jonathancasters.boardgames.ratings.GameRatings
import be.jonathancasters.boardgames.ratings.Ratings
import be.jonathancasters.boardgames.translation.Translations
import be.jonathancasters.boardgames.translation.Wording
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import org.springframework.stereotype.Component

private const val COVER_COLOURS = 8

/** Friends only see that a game is away, unless they have it themselves. */
data class LoanView(val since: LocalDate?, val borrower: String?, val isToMe: Boolean) {
    companion object {
        fun of(loan: Loan, me: Person) = LoanView(
            since = loan.since.takeIf { me is Owner || loan.isTo(me) },
            borrower = loan.borrower.name.takeIf { me is Owner },
            isToMe = loan.isTo(me),
        )
    }
}

data class RatingView(val name: String, val initials: Initials?, val score: Int, val comment: Wording?)

/** Turns games into what one person may see, in their language. */
@Component
class GameViews(private val labels: Labels, private val ratings: Ratings, private val plays: Plays, private val loans: Loans, private val covers: GameCovers, private val bggOpinions: BggOpinions, private val translations: Translations) {

    fun seenBy(me: Person, locale: Locale) = SeenBy(me, locale)

    inner class SeenBy(private val me: Person, private val locale: Locale) {
        private val mechanics = labels.all(LabelKind.MECHANICS).associateBy { it.id }
        private val tags = labels.all(LabelKind.TAGS).associateBy { it.id }
        private val ratingsPerGame = ratings.perGame()
        private val playsPerGame = plays.summaries()
        private val loanPerGame = loans.all().associateBy { it.gameId }
        private val numbersWithCover = covers.known()
        private val polls = bggOpinions.playersPolls()
        private val reading = translations.readIn(locale)

        fun of(game: Game) = GameView(game, ratingsOf(game), playsPerGame[game.id], loanPerGame[game.id], coverOf(game, "/games/${game.id}/cover"), polls[game.details.bggId] ?: PlayersPoll(), mechanics, tags, me, locale, reading)

        /** For a game of someone else. What the owner thinks of it, and when he played it, is only for him. */
        fun ofOther(game: Game, coverAddress: String) = GameView(game, GameRatings(), plays = null, loan = null, coverOf(game, coverAddress), PlayersPoll(), mechanics, tags, me, locale, reading)

        /** Ends with the number, because browsers keep a cover for a month. */
        private fun coverOf(game: Game, address: String) = game.details.bggId?.takeIf { it in numbersWithCover }?.let { "$address?v=$it" }

        fun ratingsOf(game: Game): GameRatings = ratingsPerGame[game.id] ?: GameRatings()
    }
}

class GameView(
    game: Game,
    ratings: GameRatings,
    val plays: PlaySummary?,
    loan: Loan?,
    val cover: String?,
    poll: PlayersPoll,
    mechanics: Map<Long, Label>,
    tags: Map<Long, Label>,
    me: Person,
    locale: Locale,
    reading: (String) -> Wording,
) {
    val id = game.id
    val name = game.name
    val description = game.details.description?.let(reading)
    val isExpansion = game.isExpansion
    val mechanic = mechanics[game.details.mechanicId]?.name(locale)
    val extraMechanics = mechanics.values.filter { it.id in game.details.extraMechanicIds }.map { it.name(locale) }
    val explanation = mechanics[game.details.mechanicId]?.explanation?.of(locale)
    val tags = tags.values.filter { it.id in game.details.tagIds }.map { it.name(locale) }
    val fewestPlayers = game.details.players?.first
    val mostPlayers = game.details.players?.last

    /** People also vote for numbers that the box does not allow. */
    val bestWith = poll.best.filter { game.details.players?.contains(it) != false }.toSet()
    val bestWithText = numbersText(bestWith)
    val worstWithText = numbersText(poll.worst.filter { game.details.players?.contains(it) != false }.toSet())
    val playtime = game.details.playtime?.let(::rangeText)
    val complexity = game.details.complexity?.let { numberText(it, locale) }
    val level = game.level
    val rulesVideo = game.details.rulesVideo
    val languages = game.details.languages.sorted()
    val bggAddress = game.details.bggId?.let { bggAddress(it, isExpansion) }

    /** Friends may not learn that a game is for sale. */
    val status = game.status.takeIf { me is Owner && it != Status.OWNED }
    val isInCollection = game.isInCollection
    val loan = loan?.let { LoanView.of(it, me) }

    val colour = "colour-${(game.details.mechanicId ?: 0) % COVER_COLOURS}"

    val ownerRating = ratings.owner
    val ownerComment = ratings.owner?.comment?.let(reading)
    val exactFriendsAverage = ratings.friendsAverage
    val friendsAverage = ratings.friendsAverage?.let { averageText(it, locale) }
    val friendRatings = ratings.friends.map { RatingView(it.person.name, it.person.initials, it.opinion.score, it.opinion.comment?.let(reading)) }
    val myRating = ratings.of(me)
}

fun averageText(number: BigDecimal, locale: Locale): String = numberText(number.setScale(1, RoundingMode.HALF_UP), locale)

fun numberText(number: BigDecimal, locale: Locale): String = NumberFormat.getInstance(locale).apply {
    minimumFractionDigits = 1
    maximumFractionDigits = 2
}.format(number)

fun rangeText(numbers: IntRange): String = if (numbers.first == numbers.last) "${numbers.first}" else "${numbers.first}–${numbers.last}"

/** Such as 2, 4–6. Null for no numbers. */
fun numbersText(numbers: Set<Int>): String? = numbers.sorted()
    .fold(emptyList<IntRange>()) { ranges, number -> if (ranges.lastOrNull()?.last == number - 1) ranges.dropLast(1) + listOf(ranges.last().first..number) else ranges + listOf(number..number) }
    .joinToString(", ", transform = ::rangeText).ifEmpty { null }
