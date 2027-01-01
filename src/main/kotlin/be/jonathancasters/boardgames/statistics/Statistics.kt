package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.ComplexityLevel
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.Play
import be.jonathancasters.boardgames.ratings.GameRatings
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

private const val MONTHS = 12
private const val LONGEST_LIST = 8
private const val MOST_PLAYERS = 8
private const val RATINGS_NEEDED = 3

data class Count<T>(val of: T, val number: Int)

data class Waiting(val game: Game, val lastPlayed: LocalDate?, val ownerScore: Int?)

data class Disagreement(val game: Game, val ownerScore: Int, val friendsAverage: Double) {
    val difference get() = ownerScore - friendsAverage
}

data class FeltComplexity(val game: Game, val complexity: Double, val felt: Double, val answers: Int) {
    val difference get() = felt - complexity
}

data class Judge(val person: Person, val average: Double, val ratings: Int)

/** What the collection, ratings and plays say together. Counts base games that are in the collection. */
class Statistics(
    allGames: List<Game>,
    playsAnywhere: List<Play>,
    allRatings: Map<Long, GameRatings>,
    private val people: List<Person>,
    private val today: LocalDate,
) {
    /** Not those of games that others own. */
    private val allPlays = playsAnywhere.filter { play -> allGames.any { it.id == play.gameId } }
    private val games = allGames.filter { it.isInCollection && !it.isExpansion }
    private val gamesById = games.associateBy { it.id }
    private val plays = allPlays.filter { it.gameId in gamesById }
    private val ratings = allRatings.filterKeys { it in gamesById }

    val gameCount = games.size
    val playCount = plays.sumOf { it.details.times }
    val playedGameCount = plays.distinctBy { it.gameId }.size

    val mostPlayed: List<Count<Game>> = countPlays { listOf(gamesById.getValue(it.gameId)) }

    val players: List<Count<Person>> = countPlays { play -> people.filter { it.id in play.details.playerIds } }

    /** The largest number of games that were each played at least that many times. */
    val gamesPlayedThatOften: Int =
        mostPlayed.withIndex().takeWhile { (index, game) -> game.number > index }.size

    val playsPerMonth: List<Count<YearMonth>> = (MONTHS - 1L downTo 0L).map { back ->
        val month = YearMonth.from(today).minusMonths(back)
        Count(month, allPlays.filter { YearMonth.from(it.details.date) == month }.sumOf { it.details.times })
    }

    val busiestMonth: Int = playsPerMonth.maxOf { it.number }

    val waitingForATurn: List<Waiting> = games
        .map { game -> Waiting(game, plays.filter { it.gameId == game.id }.maxOfOrNull { it.details.date }, ratings[game.id]?.owner?.score) }
        .sortedWith(compareBy<Waiting, LocalDate?>(nullsFirst()) { it.lastPlayed }.thenByDescending { it.ownerScore ?: 0 }.thenBy { it.game.name })
        .take(LONGEST_LIST)

    private val ratingsByGame = ratings.mapKeys { gamesById.getValue(it.key) }
    private val tasteMatches: List<TasteMatch> = compareTaste(ratingsByGame)
    val tasteMap: TasteMap? = drawTasteMap(people, tasteMatches, ratingsByGame)

    val judges: List<Judge> = ratings.values.flatMap { it.all }.groupBy({ it.person }, { it.opinion.score })
        .filterValues { it.size >= RATINGS_NEEDED }
        .map { (person, scores) -> Judge(person, scores.average(), scores.size) }
        .sortedBy { it.average }

    val disagreements: List<Disagreement> = ratings
        .mapNotNull { (id, ofGame) ->
            Disagreement(gamesById.getValue(id), ofGame.owner?.score ?: return@mapNotNull null, ofGame.friendsAverage?.toDouble() ?: return@mapNotNull null)
        }
        .filter { abs(it.difference) >= 1 }
        .sortedByDescending { abs(it.difference) }
        .take(LONGEST_LIST)

    val feltComplexities: List<FeltComplexity> = ratings
        .mapNotNull { (id, ofGame) ->
            val game = gamesById.getValue(id)
            val answers = ofGame.all.mapNotNull { it.opinion.felt }
            val complexity = game.details.complexity
            if (complexity == null || answers.isEmpty()) null
            else FeltComplexity(game, complexity.toDouble(), answers.map { it.middle }.average(), answers.size)
        }
        .sortedByDescending { abs(it.difference) }

    val mechanics: List<Count<Long>> = games.mapNotNull { it.details.mechanicId }.groupingBy { it }.eachCount()
        .map { (mechanic, number) -> Count(mechanic, number) }.sortedByDescending { it.number }

    /** For each complexity level, the number of games that suit 1, 2, 3 and more players. The last number is for 8 or more. */
    val offer: Map<ComplexityLevel, List<Int>> = ComplexityLevel.entries.associateWith { level ->
        (1..MOST_PLAYERS).map { players ->
            games.count { game ->
                val suits = game.details.players
                game.level == level && suits != null && (players in suits || (players == MOST_PLAYERS && suits.last > players))
            }
        }
    }

    fun comparedWith(person: Person): List<Compared> = compared(person, tasteMatches)

    fun of(person: Person, bggScores: Map<Int, Double> = emptyMap()) = MyStatistics(person, games, plays, ratings, tasteMatches, bggScores)

    fun yearOf(person: Person, firstYear: Int): MyYear? = MyYear.of(person, games, plays, today, firstYear)

    private fun <T> countPlays(who: (Play) -> List<T>): List<Count<T>> =
        plays.flatMap { play -> who(play).map { it to play.details.times } }
            .groupBy({ it.first }, { it.second })
            .map { (thing, times) -> Count(thing, times.sum()) }
            .sortedByDescending { it.number }
}
