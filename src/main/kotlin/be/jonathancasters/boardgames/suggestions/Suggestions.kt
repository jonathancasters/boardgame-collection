package be.jonathancasters.boardgames.suggestions

import be.jonathancasters.boardgames.bgg.PlayersPoll
import be.jonathancasters.boardgames.games.ComplexityLevel
import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.loans.Loan
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.Play
import be.jonathancasters.boardgames.plays.Playtimes
import be.jonathancasters.boardgames.ratings.GameRatings
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.random.Random

private const val DISLIKED = 3
private const val LONGEST_LIST = 3
private const val MOST_IDEAS = 6

/** When everybody at the table wants to play it. */
private const val POINTS_FOR_INTEREST = 2

/** A game that does not work with this number disappoints more than an ideal number pleases. */
private const val POINTS_FOR_BEST_NUMBER = 0.5
private const val POINTS_FOR_WORST_NUMBER = -1.5

/** Who plays, and what they feel like. Guests are not in the app, so only their number is known. */
data class Table(val people: List<Person>, val guests: Int = 0, val minutes: Int? = null, val hardest: ComplexityLevel? = null) {
    val size = people.size + guests
}

/** What BoardGameGeek says about this number of players. */
enum class Crowd { BEST, WORST }

/** Why a game was chosen. The expansion is needed for this number of players. */
data class Idea(
    val game: Game,
    val expansion: Game?,
    val expected: List<Expectation>,
    val newFor: List<Person>,
    val favourites: Map<Game, List<Person>>,
    val lastPlayed: LocalDate?,
    /** Has the game at home now, and can bring it. */
    val broughtBy: Person?,
    val wantedBy: List<Person>,
    val minutes: IntRange?,
    val crowd: Crowd?,
    val points: Double,
) {
    /** The owner knows most of his own games, and can explain this one to the others. */
    val isNew = expected.map { it.person }.let { people -> people.filterNot { it is Owner }.ifEmpty { people } }.all { it in newFor }
}

/** The one that is needed to play with this many people. */
fun expansionFor(players: Int, game: Game, expansions: List<Game>): Game? =
    if (game.details.players?.contains(players) != false) null else expansions.find { it.details.players?.contains(players) == true }

/** Played too recently to bring again before that day. */
data class Resting(val game: Game, val until: LocalDate)

/** Someone who is not at the table has it. */
data class Away(val game: Game, val loan: Loan)

/** The better someone likes a game, the sooner they want to play it again. */
fun restAfter(play: LocalDate, score: Double): LocalDate = when {
    score >= 9 -> play.plusWeeks(2)
    score >= 8 -> play.plusMonths(1)
    score >= 6 -> play.plusMonths(2)
    else -> play.plusMonths(4)
}

class Suggestions(
    private val table: Table,
    games: List<Game>,
    private val ratings: Map<Long, GameRatings>,
    plays: List<Play>,
    private val today: LocalDate,
    loans: List<Loan> = emptyList(),
    /** Per game, who would like to play it. */
    private val interests: Map<Long, List<Person>> = emptyMap(),
    /** Games that were chosen already, and need no suggestion. */
    chosen: Set<Long> = emptySet(),
    /** By the number of the game on BoardGameGeek. */
    private val polls: Map<Int, PlayersPoll> = emptyMap(),
) {
    private enum class Suits { YES, NO, UNKNOWN }

    private val expectations = Expectations(games, ratings)
    private val expansions = games.filter { it.isExpansion && it.isInCollection }.groupBy { it.baseGameId }
    private val playtimes = Playtimes(plays)
    private val playsPerGame = plays.groupBy { it.gameId }
    private val shelf = games.filter { it.isOnShelf && it.id !in chosen }.groupBy(::suits)
    private val byTaste = shelf[Suits.YES].orEmpty().partition { game -> table.people.none { !wants(it, game) && (ratings[game.id]?.of(it)?.score ?: 10) <= DISLIKED } }
    private val loanPerGame = loans.associateBy { it.gameId }
    val away: List<Away> = byTaste.first.mapNotNull { game -> loanPerGame[game.id]?.takeIf { broughtBy(game) == null }?.let { Away(game, it) } }.sortedBy { it.game.name }
    private val playable = byTaste.first.filter { game -> away.none { it.game == game } }

    val disliked: List<Game> = byTaste.second.sortedBy { it.name }

    val incomplete: List<Game> = shelf[Suits.UNKNOWN].orEmpty().sortedBy { it.name }
    val resting: List<Resting> = playable.mapNotNull { game -> restsUntil(game)?.let { Resting(game, it) } }.sortedBy { it.until }

    private val ideas = playable.filter { game -> resting.none { it.game == game } }.map(::idea)
        .sortedWith(compareByDescending<Idea> { it.points }.thenBy { luckOfTheDay(it.game) })

    val best: Idea? = ideas.firstOrNull()
    val familiar: List<Idea> = ideas.drop(1).filterNot { it.isNew }.take(LONGEST_LIST)
    val new: List<Idea> = ideas.drop(1).filter { it.isNew }.take(MOST_IDEAS - familiar.size)

    /** Without scores and plays, every game is equally good. This way it is not always the same one that comes first. */
    private fun luckOfTheDay(game: Game) = Random(today.toEpochDay() * 31 + game.id).nextInt()

    private fun suits(game: Game): Suits {
        val players = (listOf(game) + expansions[game.id].orEmpty()).mapNotNull { it.details.players }
        val answers = listOfNotNull(
            if (players.any { table.size in it }) true else if (game.details.players == null) null else false,
            table.minutes.let { most -> if (most == null) true else minutesOf(game)?.let { it.last <= most } },
            table.hardest.let { hardest -> if (hardest == null) true else game.level?.let { it <= hardest } },
        )
        return if (false in answers) Suits.NO else if (answers.size < 3) Suits.UNKNOWN else Suits.YES
    }

    private fun minutesOf(game: Game): IntRange? = playtimes.of(game.id, table.size) ?: game.details.playtime

    private fun broughtBy(game: Game): Person? = loanPerGame[game.id]?.let { loan -> table.people.find(loan::isTo) }

    private fun idea(game: Game): Idea {
        val expected = table.people.map { expectations.of(it, game) }
        val scores = expected.map { it.score }
        val joy = (scores.average() + scores.min()) / 2
        val tired = expected.map { partOfRestLeft(game, it) }.average()
        val unknown = table.people.count { isNewFor(it, game) } / table.people.size.toDouble()
        val plays = table.people.map { playsPastYear(it, game) }.average()
        val wantedBy = table.people.filter { wants(it, game) }
        val expansion = expansionFor(table.size, game, expansions[game.id].orEmpty())
        val crowd = if (expansion == null) crowdFor(game) else null
        val fits = when (crowd) {
            Crowd.BEST -> POINTS_FOR_BEST_NUMBER
            Crowd.WORST -> POINTS_FOR_WORST_NUMBER
            null -> 0.0
        }
        return Idea(
            game = game,
            expansion = expansion,
            expected = expected,
            newFor = table.people.filter { isNewFor(it, game) },
            favourites = expected.filter { it.isGuess }.mapNotNull { (person) -> expectations.favouriteLike(game, person)?.let { it to person } }.groupBy({ it.first }, { it.second }),
            lastPlayed = table.people.mapNotNull { lastPlay(it, game) }.maxOrNull(),
            broughtBy = broughtBy(game),
            wantedBy = wantedBy,
            minutes = minutesOf(game),
            crowd = crowd,
            points = joy + fits - 3 * tired - 0.3 * plays + 0.3 * unknown + POINTS_FOR_INTEREST * wantedBy.size / table.people.size.toDouble(),
        )
    }

    private fun crowdFor(game: Game): Crowd? = polls[game.details.bggId]?.let {
        if (table.size in it.best) Crowd.BEST else if (table.size in it.worst) Crowd.WORST else null
    }

    /** Null when at most half of the table still has enough of it. */
    private fun restsUntil(game: Game): LocalDate? = table.people
        .map { person -> lastPlay(person, game)?.takeUnless { wants(person, game) }?.let { restAfter(it, expectations.of(person, game).score) } ?: today }
        .sortedDescending()[table.people.size / 2].takeIf { it > today }

    private fun partOfRestLeft(game: Game, expected: Expectation): Double {
        val played = lastPlay(expected.person, game)?.takeUnless { wants(expected.person, game) } ?: return 0.0
        val until = restAfter(played, expected.score)
        return (ChronoUnit.DAYS.between(today, until).toDouble() / ChronoUnit.DAYS.between(played, until)).coerceAtLeast(0.0)
    }

    private fun wants(person: Person, game: Game) = interests[game.id].orEmpty().any { it.id == person.id }

    private fun lastPlay(person: Person, game: Game) = playsOf(person, game).maxOfOrNull { it.details.date }

    private fun playsOf(person: Person, game: Game) = playsPerGame[game.id].orEmpty().filter { it.includes(person) }

    private fun isNewFor(person: Person, game: Game) = ratings[game.id]?.of(person) == null && playsOf(person, game).isEmpty()

    private fun playsPastYear(person: Person, game: Game) =
        playsOf(person, game).filter { it.details.date > today.minusYears(1) }.sumOf { it.details.times }
}
