package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.Status
import be.jonathancasters.boardgames.games.ComplexityLevel
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.Play
import be.jonathancasters.boardgames.plays.PlayDetails
import be.jonathancasters.boardgames.ratings.GameRatings
import be.jonathancasters.boardgames.ratings.Opinion
import be.jonathancasters.boardgames.ratings.Rating
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val ANY = 0.05

class StatisticsTest {
    private val jonathan = Owner(1, "Jonathan", null)
    private val anna = Friend(2, "Anna", null)
    private val bram = Friend(3, "Bram", null)
    private val cato = Friend(4, "Cato", null)
    private val daan = Friend(5, "Daan", null)
    private val people = listOf(jonathan, anna, bram, cato, daan)
    private val today = LocalDate.of(2027, 2, 10)

    private fun game(id: Long, name: String = "Game $id", status: Status = Status.OWNED, players: IntRange? = null, complexity: String? = null, mechanic: Long = 1) =
        Game(id, "$id", null, status, GameDetails(name, mechanicId = mechanic, players = players, complexity = complexity?.toBigDecimal()))

    private fun play(game: Long, date: String, times: Int = 1, vararg players: Person) =
        Play(0, game, PlayDetails(LocalDate.parse(date), times, emptySet(), players.map { it.id }.toSet()))

    private fun scores(vararg scores: Pair<Person, Int>) = GameRatings(scores.map { (person, score) -> Rating(person, Opinion(score, null)) })

    private fun felt(vararg levels: Pair<Person, ComplexityLevel>) = GameRatings(levels.map { (person, level) -> Rating(person, Opinion(7, null, level)) })

    private fun statistics(games: List<Game> = emptyList(), plays: List<Play> = emptyList(), ratings: Map<Long, GameRatings> = emptyMap()) =
        Statistics(games, plays, ratings, people, today)

    @Test
    @Covers("statistics / Plays per month")
    fun `counts plays per month for a year`() {
        val statistics = statistics(listOf(game(1)), listOf(play(1, "2027-01-01", 2), play(1, "2027-01-31"), play(1, "2027-02-10"), play(1, "2026-02-28")))
        val months = statistics.playsPerMonth
        assertEquals(3, statistics.busiestMonth)
        assertEquals(12, months.size)
        assertEquals(listOf(Count(YearMonth.of(2027, 1), 3), Count(YearMonth.of(2027, 2), 1)), months.takeLast(2))
        assertEquals(4, months.sumOf { it.number })
    }

    @Test
    @Covers("statistics / Sold game")
    fun `a sold game only counts in its month`() {
        val plays = listOf(play(1, "2027-01-05", 5, anna), play(2, "2027-01-06", 2, bram), play(3, "2027-01-06", 3, bram, anna))
        val statistics = statistics(listOf(game(1, status = Status.SOLD), game(2), game(3)), plays, mapOf(1L to scores(jonathan to 9, anna to 2)))
        assertEquals(listOf(3L to 3, 2L to 2), statistics.mostPlayed.map { it.of.id to it.number })
        assertEquals(listOf(bram to 5, anna to 3), statistics.players.map { it.of to it.number })
        assertEquals(10, statistics.playsPerMonth.sumOf { it.number })
        assertEquals(emptyList(), statistics.disagreements)
        assertEquals(listOf(2, 5, 2, 2), statistics.run { listOf(gameCount, playCount, playedGameCount, gamesPlayedThatOften) })
    }

    @Test
    @Covers("statistics / Never played")
    fun `games that were never played wait at the front, favourites first`() {
        val games = listOf(game(1, "Azul"), game(2, "Root"), game(3, "Coup"), game(4, "Dixit"))
        val statistics = statistics(games, listOf(play(3, "2027-01-02"), play(4, "2027-01-01"), play(4, "2027-02-01")), mapOf(2L to scores(jonathan to 9)))
        assertEquals(listOf("Root", "Azul", "Coup", "Dixit"), statistics.waitingForATurn.map { it.game.name })
    }

    private fun ratingsOf(vararg ofGames: GameRatings) = ofGames.withIndex().associate { (index, ratings) -> index + 1L to ratings }

    private fun tasteOf(ratings: Map<Long, GameRatings>) = statistics(ratings.keys.map { game(it) }, ratings = ratings)

    private fun TasteMap.distance(one: Person, other: Person): Double {
        val (a, b) = listOf(one, other).map { person -> places.single { it.person == person } }
        return hypot(a.x - b.x, a.y - b.y)
    }

    private val TasteMap.teams get() = groups.associate { group -> group.game?.name to group.places.map { it.person }.toSet() }

    @Test
    @Covers("statistics / Same taste", "statistics / Too little in common")
    fun `compares two people by the games they both rated`() {
        val taste = tasteOf(ratingsOf(scores(anna to 8, bram to 7, cato to 1), scores(anna to 9, bram to 9), scores(anna to 5, bram to 5)))
        val (withBram, withCato) = taste.comparedWith(anna)
        assertEquals(bram, withBram.person)
        assertEquals(1 / 3.0, withBram.match.difference, 1e-9)
        assertEquals(listOf("Game 2"), withBram.match.bothLove.map { it.name })
        assertTrue(withBram.match.isCertain)
        assertEquals(cato to 1, withCato.person to withCato.match.gamesInCommon)
        assertFalse(withCato.match.isCertain)
        assertTrue(TasteMatch(anna, bram, 1.5, 3).isAlike && !TasteMatch(anna, bram, 1.6, 3).isAlike)
    }

    @Test
    fun `guesses come after everything that is certain`() {
        val taste = tasteOf(ratingsOf(scores(anna to 9, bram to 9, cato to 5), scores(anna to 9, cato to 5), scores(anna to 9, cato to 5, daan to 8)))
        assertEquals(listOf<Person>(cato, bram, daan), taste.comparedWith(anna).map { it.person })
        assertNull(taste.of(anna).closest)
        assertEquals(emptyList(), taste.of(bram).suggestions)
    }

    @Test
    @Covers("statistics / Two groups")
    fun `puts people with the same taste together on the map`() {
        val same = scores(anna to 9, bram to 8, cato to 2, daan to 2)
        val map = tasteOf(ratingsOf(same, same, same, same)).tasteMap!!
        assertEquals(1.0, map.distance(anna, bram), ANY)
        assertEquals(0.0, map.distance(cato, daan), ANY)
        assertTrue(map.distance(bram, cato) > 5)
        assertEquals(setOf<Set<Person>>(setOf(anna, bram), setOf(cato, daan)), map.teams.values.toSet())
        assertEquals(setOf<Set<Person>>(setOf(anna, bram), setOf(cato, daan)), map.bonds.map { setOf(it.from.person, it.to.person) }.toSet())
        assertEquals(listOf<Person>(jonathan), map.missing)

        val alternating = scores(anna to 9, bram to 2, cato to 9, daan to 2)
        val other = tasteOf(ratingsOf(alternating, alternating, alternating, alternating)).tasteMap!!
        assertEquals(setOf<Set<Person>>(setOf(anna, cato), setOf(bram, daan)), other.teams.values.toSet())
        assertTrue(other.bonds.all { (from, to) -> hypot(from.x - to.x, from.y - to.y) < 0.5 })
    }

    @Test
    @Covers("statistics / Name of a group")
    fun `a group is named after its favourite, and no two groups share a name`() {
        val taste = ratingsOf(
            scores(anna to 1, bram to 2, cato to 6, daan to 6),
            scores(anna to 9, bram to 9, cato to 7, daan to 7),
            scores(anna to 10, bram to 7, cato to 1, daan to 1),
        )
        assertEquals(mapOf<String?, Set<Person>>("Game 2" to setOf(anna, bram), "Game 1" to setOf(cato, daan)), tasteOf(taste).tasteMap!!.teams)
        assertEquals(setOf<String?>(null), scores(anna to 5, bram to 5).let { tasteOf(ratingsOf(it, it, it)).tasteMap!!.teams.keys })
    }

    @Test
    fun `someone joins a group only when they agree with all of it`() {
        fun teams(ofCato: Int) = scores(anna to 5, bram to 6, cato to ofCato).let { tasteOf(ratingsOf(it, it, it)).tasteMap!!.teams.values.toSet() }
        assertEquals(setOf<Set<Person>>(setOf(anna, bram, cato)), teams(ofCato = 7))
        assertEquals(setOf<Set<Person>>(setOf(anna, bram)), teams(ofCato = 8))
    }

    @Test
    @Covers("statistics / First ratings", "statistics / Nobody to compare")
    fun `one game is enough for a map, but only as a guess`() {
        val map = tasteOf(ratingsOf(scores(jonathan to 9, anna to 9, bram to 9, cato to 4))).tasteMap!!
        assertEquals(setOf<Person>(jonathan, anna, bram, cato), map.places.map { it.person }.toSet())
        assertEquals(3, map.bonds.size)
        assertTrue(map.bonds.none { it.isCertain })
        assertEquals(emptyList(), map.groups)
        assertNull(tasteOf(ratingsOf(scores(anna to 9), scores(bram to 9))).tasteMap)
    }

    @Test
    fun `a certain comparison counts for more than a guess`() {
        val map = tasteOf(ratingsOf(scores(anna to 5, bram to 5, cato to 5), scores(anna to 5, bram to 5), scores(anna to 5, bram to 5), scores(anna to 9, daan to 9), scores(bram to 1, daan to 9)))
            .tasteMap!!
        assertTrue(map.distance(anna, bram) < map.distance(anna, daan))
        assertTrue(map.distance(anna, bram) < 1.5)
    }

    @Test
    @Covers("statistics / Two circles of friends")
    fun `people who cannot be compared stand apart on the same map`() {
        val map = tasteOf(ratingsOf(scores(anna to 9, bram to 9), scores(cato to 2, daan to 3))).tasteMap!!
        assertEquals(setOf<Person>(anna, bram, cato, daan), map.places.map { it.person }.toSet())
        assertTrue(map.hasUnknownDistances)
        val (pair, others) = map.places.partition { it.person in listOf<Person>(anna, bram) }
        assertEquals(3.0, others.minOf { it.x } - pair.maxOf { it.x }, ANY)
        assertEquals(1.0, map.distance(cato, daan), ANY)
        assertFalse(tasteOf(ratingsOf(scores(anna to 9, bram to 2))).tasteMap!!.hasUnknownDistances)
    }

    @Test
    fun `the picture keeps the proportions of the map and lies flat`() {
        val games = (1L..3L).associateWith { scores(jonathan to 1, anna to 4, bram to 10) }
        val drawing = MapDrawing(statistics(games.keys.map { game(it) }, ratings = games).tasteMap!!) { it.name }
        val (one, two, three) = drawing.dots
        assertEquals(2.0, hypot(two.x - three.x, two.y - three.y) / hypot(one.x - two.x, one.y - two.y), ANY)
        assertEquals(one.y, three.y, 5.0)
        assertEquals(drawing.width.toDouble(), one.x + three.x, 1.0)
    }

    @Test
    fun `names on the map do not cover each other`() {
        val games = (1L..3L).associateWith { scores(jonathan to 5, anna to 9, bram to 9, cato to 9, daan to 1) }
        val drawing = MapDrawing(statistics(games.keys.map { game(it) }, ratings = games).tasteMap!!) { it.name }
        val dots = drawing.dots
        dots.forEachIndexed { index, one -> dots.drop(index + 1).forEach { assertTrue(hypot(one.x - it.x, one.y - it.y) > 30, "$one $it") } }
        dots.forEach { assertTrue(it.x in 0.0..drawing.width.toDouble() && it.y in 0.0..drawing.height.toDouble(), "$it") }
        assertEquals(3, drawing.lines.size)
        assertEquals(listOf(3), drawing.clouds.map { it.links.size })
        assertTrue(drawing.clouds.single().top - 44 > 0)
        assertFalse(drawing.hasGuesses)
    }

    @Test
    @Covers("statistics / Biggest difference")
    fun `shows where the owner stands alone, and who is strict`() {
        val ratings = mapOf(1L to scores(jonathan to 8, anna to 6), 2L to scores(jonathan to 9, anna to 3, bram to 5), 3L to scores(jonathan to 7, anna to 7), 4L to scores(anna to 1))
        val statistics = statistics((1L..4L).map { game(it) }, ratings = ratings)
        assertEquals(listOf(2L to 5.0, 1L to 2.0), statistics.disagreements.map { it.game.id to it.difference })
        assertEquals(listOf(Judge(anna, 4.25, 4), Judge(jonathan, 8.0, 3)), statistics.judges)
    }

    @Test
    @Covers("statistics / More complex than it looks")
    fun `compares the complexity with how complex a game felt`() {
        val games = listOf(game(1, complexity = "3.0"), game(2, complexity = "2.0"), game(3))
        val ratings = mapOf(
            1L to felt(anna to ComplexityLevel.NORMAL),
            2L to felt(anna to ComplexityLevel.CHALLENGING, bram to ComplexityLevel.CHALLENGING),
            3L to felt(anna to ComplexityLevel.HARD),
        )
        assertEquals(listOf(FeltComplexity(games[1], 2.0, 3.5, 2), FeltComplexity(games[0], 3.0, 2.5, 1)), statistics(games, ratings = ratings).feltComplexities)
        assertEquals(1.5, statistics(games, ratings = ratings).feltComplexities.first().difference)
    }

    @Test
    @Covers("statistics / Gap")
    fun `shows for how many players there is nothing to play`() {
        val offer = statistics(listOf(game(1, players = 2..4, complexity = "3.5"), game(2, players = 4..12, complexity = "1.2"), game(3, complexity = "3.5"), game(4, players = 1..2))).offer
        assertEquals(listOf(0, 1, 1, 1, 0, 0, 0, 0), offer[ComplexityLevel.CHALLENGING])
        assertEquals(listOf(0, 0, 0, 1, 1, 1, 1, 1), offer[ComplexityLevel.EASY])
    }

    @Test
    @Covers("game-collection / Count the main mechanic")
    fun `only the main mechanic counts`() {
        val everdell = game(1, mechanic = 7).let { it.copy(details = it.details.copy(extraMechanicIds = setOf(8))) }
        val ratings = mapOf(1L to scores(anna to 9))
        assertEquals(listOf(Count(7L, 1)), statistics(listOf(everdell), ratings = ratings).mechanics)
        val hollow = game(2, mechanic = 9).let { it.copy(details = it.details.copy(extraMechanicIds = setOf(8))) }
        val mine = MyStatistics(anna, listOf(everdell, hollow), emptyList(), ratings + (2L to scores(anna to 9)), emptyList())
        assertNull(mine.mechanic, "two different ones say nothing yet")
    }

    @Test
    @Covers("statistics / Favourite game", "statistics / Favourite mechanic")
    fun `knows what someone likes best`() {
        val (dice, cooperative) = 7L to 8L
        val games = listOf(game(1, "Azul", complexity = "1.5", mechanic = dice), game(2, "Root", complexity = "3.5", mechanic = dice), game(3, "Pandemic", complexity = "1.5", mechanic = cooperative))
        val mine = statistics(games, ratings = mapOf(1L to scores(anna to 9, bram to 1), 2L to scores(anna to 8), 3L to scores(anna to 10))).of(anna)
        assertEquals(listOf("Pandemic") to 10, mine.favourites.map { it.name } to mine.highestScore)
        assertEquals(Favourite(dice, 8.5), mine.mechanic)
        assertEquals(Favourite(ComplexityLevel.EASY, 9.5), mine.level)

        val tied = statistics(games, ratings = mapOf(1L to scores(anna to 9), 2L to scores(anna to 9))).of(anna)
        assertEquals(listOf("Azul", "Root"), tied.favourites.map { it.name })
        assertNull(statistics(games).of(anna).highestScore)
    }

    @Test
    @Covers("statistics / Own plays")
    fun `counts only the plays that someone joined`() {
        val plays = listOf(play(1, "2027-01-01", 3, bram), play(1, "2027-01-02", 2, anna, bram), play(2, "2027-01-03", 4, anna))
        val mine = statistics(listOf(game(1), game(2)), plays).of(anna)
        assertEquals(listOf(2L to 4, 1L to 2), mine.mostPlayed.map { it.of.id to it.number })
        assertEquals(6, mine.timesPlayed)
    }

    @Test
    @Covers("statistics / Something for you")
    fun `suggests what people with the same taste love`() {
        val common = (1L..3L).associateWith { scores(anna to 7, bram to 7, cato to 2) }
        val ratings = common + mapOf(
            4L to scores(bram to 8), 5L to scores(bram to 7), 6L to scores(cato to 10), 7L to scores(bram to 8, anna to 6),
            8L to scores(bram to 9, jonathan to 9), 9L to scores(bram to 10),
        ) + (10L..12L).associateWith { scores(anna to 5, jonathan to 5) }
        val games = (1L..12L).map { game(it, status = if (it == 9L) Status.SOLD else Status.OWNED) }
        val mine = statistics(games, ratings = ratings).of(anna)
        assertEquals(listOf(8L to 9, 4L to 8), mine.suggestions.map { it.game.id to it.score })
        assertEquals(setOf(jonathan, bram, cato), mine.compared.map { it.person }.toSet())
        assertEquals(3, mine.compared.size)
    }
}
