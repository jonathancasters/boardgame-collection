package be.jonathancasters.boardgames.suggestions

import be.jonathancasters.boardgames.games.ComplexityLevel
import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.Play
import be.jonathancasters.boardgames.ratings.GameRatings
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private const val DISLIKED = 3
private const val LONGEST_LIST = 3

/** Who plays, and what they feel like. Guests are not in the app, so only their number is known. */
data class Table(val people: List<Person>, val guests: Int = 0, val minutes: Int? = null, val hardest: ComplexityLevel? = null) {
    val size = people.size + guests
}

/** Why a game was chosen. The expansion is needed for this number of players. */
data class Idea(
    val game: Game,
    val expansion: Game?,
    val expected: List<Expectation>,
    val newFor: List<Person>,
    val favourites: Map<Game, List<Person>>,
    val lastPlayed: LocalDate?,
    val points: Double,
) {
    val isNew = newFor.size == expected.size
}

/** Played too recently to bring again before that day. */
data class Resting(val game: Game, val until: LocalDate)

/** The better someone likes a game, the sooner they want to play it again. */
fun restAfter(play: LocalDate, score: Double): LocalDate = when {
    score >= 9 -> play.plusWeeks(2)
    score >= 8 -> play.plusMonths(1)
    score >= 6 -> play.plusMonths(2)
    else -> play.plusMonths(4)
}

class Suggestions(private val table: Table, games: List<Game>, private val ratings: Map<Long, GameRatings>, plays: List<Play>, private val today: LocalDate) {
    private enum class Suits { YES, NO, UNKNOWN }

    private val expectations = Expectations(games, ratings)
    private val expansions = games.filter { it.isExpansion && it.isInCollection }.groupBy { it.baseGameId }
    private val playsPerGame = plays.groupBy { it.gameId }
    private val shelf = games.filter { !it.isExpansion && it.isInCollection }.groupBy(::suits)
    private val playable = shelf[Suits.YES].orEmpty().filter { game -> table.people.none { (ratings[game.id]?.of(it)?.score ?: 10) <= DISLIKED } }

    val incomplete: List<Game> = shelf[Suits.UNKNOWN].orEmpty().sortedBy { it.name }
    val resting: List<Resting> = playable.mapNotNull { game -> restsUntil(game)?.let { Resting(game, it) } }.sortedBy { it.until }

    private val ideas = playable.filter { game -> resting.none { it.game == game } }.map(::idea)
        .sortedWith(compareByDescending<Idea> { it.points }.thenBy { it.game.name })

    val best: Idea? = ideas.firstOrNull()
    val familiar: List<Idea> = ideas.drop(1).filterNot { it.isNew }.take(LONGEST_LIST)
    val new: List<Idea> = ideas.drop(1).filter { it.isNew }.take(LONGEST_LIST)

    private fun suits(game: Game): Suits {
        val players = (listOf(game) + expansions[game.id].orEmpty()).mapNotNull { it.details.players }
        val answers = listOfNotNull(
            if (players.isEmpty()) null else players.any { table.size in it },
            table.minutes.let { most -> if (most == null) true else game.details.playtimeMinutes?.let { it <= most } },
            table.hardest.let { hardest -> if (hardest == null) true else game.level?.let { it <= hardest } },
        )
        return if (false in answers) Suits.NO else if (answers.size < 3) Suits.UNKNOWN else Suits.YES
    }

    private fun idea(game: Game): Idea {
        val expected = table.people.map { expectations.of(it, game) }
        val scores = expected.map { it.score }
        val joy = 0.7 * scores.average() + 0.3 * scores.min()
        val tired = expected.map { partOfRestLeft(game, it) }.average()
        val variety = table.people.map { 1.0 / (1 + timesKnown(it, game)) }.average()
        return Idea(
            game = game,
            expansion = if (game.details.players?.contains(table.size) == true) null else expansions[game.id].orEmpty().first { it.details.players?.contains(table.size) == true },
            expected = expected,
            newFor = table.people.filter { isNewFor(it, game) },
            favourites = expected.filter { it.isGuess }.mapNotNull { (person) -> expectations.favouriteLike(game, person)?.let { it to person } }.groupBy({ it.first }, { it.second }),
            lastPlayed = table.people.mapNotNull { lastPlay(it, game) }.maxOrNull(),
            points = joy - 3 * tired + variety / 2,
        )
    }

    /** Null when at most half of the table still has enough of it. */
    private fun restsUntil(game: Game): LocalDate? = table.people
        .map { person -> lastPlay(person, game)?.let { restAfter(it, expectations.of(person, game).score) } ?: today }
        .sortedDescending()[table.people.size / 2].takeIf { it > today }

    private fun partOfRestLeft(game: Game, expected: Expectation): Double {
        val played = lastPlay(expected.person, game) ?: return 0.0
        val until = restAfter(played, expected.score)
        return (ChronoUnit.DAYS.between(today, until).toDouble() / ChronoUnit.DAYS.between(played, until)).coerceAtLeast(0.0)
    }

    private fun lastPlay(person: Person, game: Game) = playsOf(person, game).maxOfOrNull { it.details.date }

    private fun playsOf(person: Person, game: Game) = playsPerGame[game.id].orEmpty().filter { it.includes(person) }

    private fun isNewFor(person: Person, game: Game) = ratings[game.id]?.of(person) == null && playsOf(person, game).isEmpty()

    /** A score without a play means that it was played before plays were logged. */
    private fun timesKnown(person: Person, game: Game): Int {
        val plays = playsOf(person, game)
        return if (plays.isEmpty()) (if (isNewFor(person, game)) 0 else 1)
        else plays.filter { it.details.date > today.minusYears(1) }.sumOf { it.details.times }
    }
}
