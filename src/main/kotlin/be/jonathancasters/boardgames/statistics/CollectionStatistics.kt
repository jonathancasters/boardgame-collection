package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.games.ComplexityLevel
import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Person
import java.time.LocalDate
import kotlin.math.abs

private const val LONGEST_LIST = 5
private const val MOST_WAITING = 8
private const val RECENT_DAYS = 30L

/** The last column of the offer is for this many or more. */
private const val MOST_PLAYERS = 8
private const val PLAYS_TO_COMPARE = 5

private const val GAMES_FOR_A_KIND = 3
private const val MOST_KINDS = 6
private const val PLAYS_FOR_KINDS = 10

private const val ANSWERS_NEEDED = 2

/** Answers are whole levels, so a smaller difference is only rounding. */
private const val CLEAR_DIFFERENCE = 0.75

private const val SHARED_GAMES_NEEDED = 5

data class Waiting(val game: Game, val askedBy: List<Person>, val lastPlayed: LocalDate?, val ownerScore: Int?)

data class FeltComplexity(val game: Game, val complexity: Double, val felt: Double, val answers: Int) {
    val difference get() = felt - complexity
}

/** In points, below zero when this person gives less than the others for the same games. */
data class Strictness(val person: Person, val difference: Double) {
    /** From 0 for three points stricter to 1 for three points milder. */
    val place get() = (difference.coerceIn(-3.0, 3.0) + 3) / 6
}

/** Games in the same category. One game can be in more of them. */
data class Kind(val category: String, val owned: Int, val played: Int)

/** How many games suit each number of players, for each complexity. */
data class Offer(val rows: Map<ComplexityLevel, List<Int>>, val missing: Int) {
    private val most = rows.values.flatten().max().coerceAtLeast(1)

    /** From 0 for a gap to 4 for the fullest place. */
    fun shade(number: Int): Int = (number * 4 + most - 1) / most
}

/** How many people sit at the table, each evening with a game counting once. */
data class TableSizes(val numbers: List<Int>) {
    val most = numbers.max()

    /** Null when two numbers are as usual as each other. */
    val usual: Int? = numbers.withIndex().filter { it.value == most }.singleOrNull()?.let { it.index + 1 }
}

/** What the owner can learn about the collection. Friends never see this. */
class CollectionStatistics(
    private val counted: Counted,
    private val people: List<Person>,
    /** For each game, who would like to play it. */
    interests: Map<Long, List<Person>>,
    lentOut: Set<Long>,
    askedYear: Int?,
    today: LocalDate,
) {
    private val games = counted.games
    private val plays = counted.plays
    private val playedIds = plays.map { it.gameId }.toSet()

    val gameCount = games.size
    val playCount = plays.sumOf { it.details.times }
    val playedGameCount = playedIds.size

    val waiting: List<Waiting> = games.filter { it.id !in lentOut }
        .map { game -> Waiting(game, interests[game.id].orEmpty().filter { it is Friend }, plays.filter { it.gameId == game.id }.maxOfOrNull { it.details.date }, counted.ratings[game]?.owner?.score) }
        .filter { it.askedBy.isNotEmpty() || it.lastPlayed == null || it.lastPlayed < today.minusDays(RECENT_DAYS) }
        .sortedWith(
            compareByDescending<Waiting> { it.askedBy.size }.thenBy(nullsFirst()) { it.lastPlayed }
                .thenByDescending { it.ownerScore ?: 0 }.thenBy { it.game.name.lowercase() },
        ).take(MOST_WAITING)

    val offer = Offer(
        rows = ComplexityLevel.entries.associateWith { level -> (1..MOST_PLAYERS).map { players -> games.count { it.level == level && it.suits(players) } } },
        missing = games.count { it.level == null || it.details.players == null },
    )

    val tableSizes: TableSizes? = plays.map { it.tableSize }.filter { it > 0 }.takeIf { it.size >= PLAYS_TO_COMPARE }
        ?.let { sizes -> TableSizes((1..MOST_PLAYERS).map { column -> sizes.count { it.coerceAtMost(MOST_PLAYERS) == column } }) }

    val suitingUsual: Int = tableSizes?.usual?.let { usual -> games.count { it.suits(usual) } } ?: 0

    val years = yearsOf(counted.playsOfOwnGames)
    val year: CollectionYear? = chosenYear(years, askedYear)?.let { CollectionYear(it, counted, people, today) }

    val kinds: List<Kind> = if (playCount < PLAYS_FOR_KINDS) emptyList() else games.flatMap { game -> game.kinds.categories.map { it to game } }.groupBy({ it.first }, { it.second })
        .map { (category, ofKind) -> Kind(category, ofKind.size, ofKind.count { it.id in playedIds }) }
        .filter { it.owned >= GAMES_FOR_A_KIND }.sortedWith(compareByDescending<Kind> { it.owned }.thenBy { it.category }).take(MOST_KINDS)

    val feltComplexities: List<FeltComplexity> = counted.ratings.mapNotNull { (game, ofGame) ->
        val answers = ofGame.all.mapNotNull { it.opinion.felt }
        game.details.complexity?.takeIf { answers.size >= ANSWERS_NEEDED }?.let { FeltComplexity(game, it.toDouble(), answers.map { level -> level.middle }.average(), answers.size) }
    }.filter { abs(it.difference) >= CLEAR_DIFFERENCE }.sortedByDescending { abs(it.difference) }.take(LONGEST_LIST)

    val strictness: List<Strictness> = people.mapNotNull { person ->
        val differences = counted.ratings.values.mapNotNull { ofGame ->
            val others = ofGame.all.filter { it.person.id != person.id }
            ofGame.of(person)?.takeIf { others.isNotEmpty() }?.let { it.score - others.map { other -> other.opinion.score }.average() }
        }
        if (differences.size < SHARED_GAMES_NEEDED) null else Strictness(person, differences.average())
    }.sortedBy { it.difference }

    private fun Game.suits(players: Int): Boolean =
        details.players?.let { players in it || (players == MOST_PLAYERS && it.last > players) } == true
}

/** The plays of one year. */
class CollectionYear(val year: Int, counted: Counted, people: List<Person>, today: LocalDate) {
    private val plays = counted.plays.filter { it.details.date.year == year }

    /** Also of games that were sold since. */
    val months = Months(year, counted.playsOfOwnGames, today)
    val mostPlayed: List<Count<Game>> = counted.timesPerGame(plays).take(LONGEST_LIST)
    val players: List<Count<Person>> = people.map { person -> Count(person, plays.filter { it.includes(person) }.sumOf { it.details.times }) }
        .filter { it.number > 0 }.sortedByDescending { it.number }.take(LONGEST_LIST)
    val hasBars = suitsBars(mostPlayed) || suitsBars(players)
}
