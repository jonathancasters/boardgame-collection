package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.bgg.Kinds
import be.jonathancasters.boardgames.games.ComplexityLevel
import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.Status
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.Play
import be.jonathancasters.boardgames.plays.PlayDetails
import be.jonathancasters.boardgames.ratings.GameRatings
import be.jonathancasters.boardgames.ratings.Opinion
import be.jonathancasters.boardgames.ratings.Rating
import java.time.LocalDate

/** People, games, plays and scores to make statistics from. */
abstract class StatisticsSamples {
    protected val jonathan = Owner(1, "Jonathan", null)
    protected val anna = Friend(2, "Anna", null)
    protected val bram = Friend(3, "Bram", null)
    protected val cato = Friend(4, "Cato", null)
    protected val daan = Friend(5, "Daan", null)
    protected val people = listOf(jonathan, anna, bram, cato, daan)
    protected val today: LocalDate = LocalDate.of(2027, 2, 10)

    protected fun game(id: Long, name: String = "Game $id", status: Status = Status.OWNED, players: IntRange? = null, complexity: String? = null, kinds: Set<String> = setOf("Economic")) =
        Game(id, "$id", null, status, GameDetails(name, players = players, complexity = complexity?.toBigDecimal(), bggId = id.toInt()), Kinds(kinds, kinds))

    protected fun play(game: Long, date: String, times: Int = 1, vararg players: Person, minutes: Int? = null) =
        Play(0, game, PlayDetails(LocalDate.parse(date), times, emptySet(), players.map { it.id }.toSet(), minutes = minutes))

    protected fun scores(vararg scores: Pair<Person, Int>) = GameRatings(scores.map { (person, score) -> Rating(person, Opinion(score, null)) })

    protected fun felt(vararg levels: Pair<Person, ComplexityLevel>) = GameRatings(levels.map { (person, level) -> Rating(person, Opinion(7, null, level)) })

    protected fun taste(ratings: Map<Long, GameRatings>, games: List<Game> = ratings.keys.map { game(it) }, plays: List<Play> = emptyList()) =
        TasteStatistics(Counted(games, plays, ratings), people)
}
