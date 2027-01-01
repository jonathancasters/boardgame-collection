package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.Status
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.Play
import be.jonathancasters.boardgames.plays.PlayDetails
import be.jonathancasters.boardgames.ratings.GameRatings
import be.jonathancasters.boardgames.ratings.Opinion
import be.jonathancasters.boardgames.ratings.Rating
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MyStatisticsTest {
    private val people = listOf("Anna", "Bram", "Cato", "Daan").mapIndexed { id, name -> Friend(id + 2L, name, null) }
    private val anna = people.first()

    private fun game(id: Long, name: String, mechanic: Long? = null, extra: Set<Long> = emptySet()) =
        Game(id, "$id", null, Status.OWNED, GameDetails(name, mechanicId = mechanic, extraMechanicIds = extra, bggId = id.toInt()))

    private val azul = game(1, "Azul")
    private val root = game(2, "Root")
    private val coup = game(3, "Coup")
    private val games = listOf(azul, root, coup)

    private fun scores(vararg scores: Pair<Person, Int>) = GameRatings(scores.map { (person, score) -> Rating(person, Opinion(score, null)) })

    private fun play(game: Game, date: String, minutes: Int? = null, times: Int = 1, players: List<Person> = listOf(anna)) =
        Play(0, game.id, PlayDetails(LocalDate.parse(date), times, playerIds = players.map { it.id }.toSet(), minutes = minutes))

    private fun yearOf(today: String, vararg plays: Play) =
        Statistics(games, plays.toList(), emptyMap(), people, LocalDate.parse(today)).yearOf(anna, firstYear = 2027)

    private fun mine(ratings: Map<Long, GameRatings>, bgg: Map<Int, Double> = emptyMap(), games: List<Game> = this.games, plays: List<Play> = emptyList()) =
        Statistics(games, plays, ratings, people, LocalDate.of(2027, 3, 1)).of(anna, bgg)

    @Test
    @Covers("statistics / This year")
    fun `adds up the year`() {
        val year = yearOf("2027-03-01", play(azul, "2027-01-02", minutes = 45), play(azul, "2027-01-03"), play(root, "2027-02-01"), play(coup, "2027-02-01", minutes = 30, players = people.drop(1)))!!
        assertEquals(listOf(2027, 3, 2, 45), listOf(year.year, year.timesPlayed, year.differentGames, year.minutes))
        assertEquals(listOf(azul), year.favourites)
        assertNull(year.newGames, "in the first year, everything would be new")
        assertEquals(emptyList(), yearOf("2027-03-01", play(azul, "2027-01-02"), play(root, "2027-01-02"))!!.favourites)
    }

    @Test
    @Covers("statistics / New to her", "statistics / January")
    fun `looks back until there is something new to tell`() {
        val last = play(azul, "2028-05-01")
        assertEquals(2028, yearOf("2029-01-02", last)!!.year)
        val year = yearOf("2029-01-09", last, play(azul, "2029-01-08"), play(root, "2029-01-08"))!!
        assertEquals(listOf(2029, 2, 1), listOf(year.year, year.timesPlayed, year.newGames))
        assertNull(yearOf("2030-01-02", last))
    }

    @Test
    @Covers("statistics / Nobody else knows it")
    fun `points out what hardly anybody else knows`() {
        val (_, bram, cato, daan) = people
        val ratings = mapOf(1L to scores(anna to 9, bram to 9, cato to 5), 2L to scores(anna to 8, daan to 3), 3L to scores(anna to 9))
        assertEquals(listOf(coup, root), mine(ratings).gems)
        assertEquals(emptyList(), mine(ratings + (3L to scores(anna to 7)) - 2L).gems)
        assertEquals(emptyList(), mine(ratings - 2L).gems, "only three people rate")
    }

    @Test
    @Covers("statistics / Milder")
    fun `compares with BoardGameGeek`() {
        val ratings = games.associate { it.id to scores(anna to 9) }
        val bgg = mapOf(1 to 7.0, 2 to 8.5, 3 to 6.0)
        val mine = mine(ratings, bgg)
        assertEquals(1.83, mine.moreThanBgg!!, 0.01)
        assertEquals(listOf(coup, azul), mine.farthestFromBgg.map { it.game })
        assertNull(mine(ratings, bgg - 1).moreThanBgg)
    }

    @Test
    @Covers("statistics / More of the same")
    fun `points to more of the favourite kind`() {
        val (dice, cards) = 7L to 8L
        val games = listOf(game(1, "Azul", dice), game(2, "Root", dice), game(3, "King of Tokyo", dice), game(4, "Played", dice), game(5, "Both", cards, setOf(dice)), game(6, "Uno", cards))
        val ratings = mapOf(1L to scores(anna to 9), 2L to scores(anna to 9))
        assertEquals(listOf("Both", "King of Tokyo"), mine(ratings, games = games, plays = listOf(play(games[3], "2027-01-02"))).untried.map { it.name })
        assertEquals(emptyList(), mine(emptyMap(), games = games).untried)
    }
}
