package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.Status
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.ratings.GameRatings
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val ANY = 0.05

class TasteTest : StatisticsSamples() {
    private fun ratingsOf(vararg ofGames: GameRatings) = ofGames.withIndex().associate { (index, ratings) -> index + 1L to ratings }

    private fun TasteMap.distance(one: Person, other: Person): Double {
        val (a, b) = listOf(one, other).map { person -> places.single { it.person == person } }
        return hypot(a.x - b.x, a.y - b.y)
    }

    private val TasteMap.teams get() = groups.associate { group -> group.game?.name to group.places.map { it.person }.toSet() }

    @Test
    @Covers("statistics / Same taste", "statistics / Too little in common")
    fun `compares two people by the games they both rated`() {
        val taste = taste(ratingsOf(scores(anna to 8, bram to 7, cato to 1), scores(anna to 9, bram to 9), scores(anna to 5, bram to 5), scores(anna to 5, bram to 5)))
        val (withBram, withCato) = taste.comparedWith(anna)
        assertEquals(bram, withBram.person)
        assertEquals(1 / 4.0, withBram.match.difference, 1e-9)
        assertEquals(listOf("Game 2"), withBram.match.bothLove.map { it.name })
        assertTrue(withBram.match.isCertain)
        assertEquals(cato to 1, withCato.person to withCato.match.gamesInCommon)
        assertFalse(withCato.match.isCertain)
        assertEquals(listOf(Likeness.VERY, Likeness.A_BIT, Likeness.A_BIT, Likeness.NOT), listOf(1.25, 1.3, 2.0, 2.1).map { TasteMatch(anna, bram, it, 4).likeness })
    }

    @Test
    fun `guesses come after everything that is certain`() {
        val taste = taste(ratingsOf(scores(anna to 9, bram to 9, cato to 5), scores(anna to 9, cato to 5), scores(anna to 9, cato to 5), scores(anna to 9, cato to 5, daan to 8)))
        assertEquals(listOf<Person>(cato, bram, daan), taste.comparedWith(anna).map { it.person })
        assertNull(taste.of(anna).closest)
        assertEquals(emptyList(), taste.of(bram).suggestions)
    }

    @Test
    @Covers("statistics / Two groups")
    fun `puts people with the same taste together on the map`() {
        val same = scores(anna to 9, bram to 8, cato to 2, daan to 2)
        val map = taste(ratingsOf(same, same, same, same)).map!!
        assertEquals(1.0, map.distance(anna, bram), ANY)
        assertEquals(0.0, map.distance(cato, daan), ANY)
        assertTrue(map.distance(bram, cato) > 5)
        assertEquals(setOf<Set<Person>>(setOf(anna, bram), setOf(cato, daan)), map.teams.values.toSet())
        assertEquals(setOf<Set<Person>>(setOf(anna, bram), setOf(cato, daan)), map.bonds.map { setOf(it.from.person, it.to.person) }.toSet())
        assertEquals(listOf<Person>(jonathan), map.missing)

        val alternating = scores(anna to 9, bram to 2, cato to 9, daan to 2)
        val other = taste(ratingsOf(alternating, alternating, alternating, alternating)).map!!
        assertEquals(setOf<Set<Person>>(setOf(anna, cato), setOf(bram, daan)), other.teams.values.toSet())
        assertTrue(other.bonds.all { (from, to) -> hypot(from.x - to.x, from.y - to.y) < 0.5 })
    }

    @Test
    @Covers("statistics / Name of a group")
    fun `a group is named after its favourite, and no two groups share a name`() {
        val taste = ratingsOf(
            scores(anna to 1, bram to 2, cato to 6, daan to 6),
            scores(anna to 9, bram to 9, cato to 7, daan to 7),
            scores(anna to 10, bram to 8, cato to 1, daan to 1),
            scores(anna to 1, bram to 1, cato to 5, daan to 5),
        )
        assertEquals(mapOf<String?, Set<Person>>("Game 2" to setOf(anna, bram), "Game 1" to setOf(cato, daan)), taste(taste).map!!.teams)
        assertEquals(setOf<String?>(null), scores(anna to 5, bram to 5).let { taste(ratingsOf(it, it, it, it)).map!!.teams.keys })
    }

    @Test
    fun `someone joins a group only when they agree with all of it`() {
        fun teams(ofCato: Int) = scores(anna to 5, bram to 6, cato to ofCato).let { taste(ratingsOf(it, it, it, it)).map!!.teams.values.toSet() }
        assertEquals(setOf<Set<Person>>(setOf(anna, bram, cato)), teams(ofCato = 6))
        assertEquals(setOf<Set<Person>>(setOf(anna, bram)), teams(ofCato = 7))
    }

    @Test
    @Covers("statistics / First ratings", "statistics / Nobody to compare")
    fun `one game is enough for a map, but only as a guess`() {
        val map = taste(ratingsOf(scores(jonathan to 9, anna to 9, bram to 9, cato to 4))).map!!
        assertEquals(setOf<Person>(jonathan, anna, bram, cato), map.places.map { it.person }.toSet())
        assertEquals(3, map.bonds.size)
        assertTrue(map.bonds.none { it.isCertain })
        assertEquals(emptyList(), map.groups)
        assertNull(taste(ratingsOf(scores(anna to 9), scores(bram to 9))).map)
    }

    @Test
    fun `a certain comparison counts for more than a guess`() {
        val map = taste(ratingsOf(scores(anna to 5, bram to 5, cato to 5), scores(anna to 5, bram to 5), scores(anna to 5, bram to 5), scores(anna to 5, bram to 5), scores(anna to 9, daan to 9), scores(bram to 1, daan to 9)))
            .map!!
        assertTrue(map.distance(anna, bram) < map.distance(anna, daan))
        assertTrue(map.distance(anna, bram) < 1.5)
    }

    @Test
    @Covers("statistics / Two circles of friends")
    fun `people who cannot be compared stand apart on the same map`() {
        val map = taste(ratingsOf(scores(anna to 9, bram to 9), scores(cato to 2, daan to 3))).map!!
        assertEquals(setOf<Person>(anna, bram, cato, daan), map.places.map { it.person }.toSet())
        assertTrue(map.hasUnknownDistances)
        val (pair, others) = map.places.partition { it.person in listOf<Person>(anna, bram) }
        assertEquals(3.0, others.minOf { it.x } - pair.maxOf { it.x }, ANY)
        assertEquals(1.0, map.distance(cato, daan), ANY)
        assertFalse(taste(ratingsOf(scores(anna to 9, bram to 2))).map!!.hasUnknownDistances)
    }

    @Test
    fun `the picture keeps the proportions of the map and lies flat`() {
        val games = (1L..4L).associateWith { scores(jonathan to 1, anna to 4, bram to 10) }
        val drawing = MapDrawing(taste(games).map!!) { it.name }
        val (one, two, three) = drawing.dots
        assertEquals(2.0, hypot(two.x - three.x, two.y - three.y) / hypot(one.x - two.x, one.y - two.y), ANY)
        assertEquals(one.y, three.y, 5.0)
        assertEquals(drawing.width.toDouble(), one.x + three.x, 1.0)
    }

    @Test
    fun `names on the map do not cover each other`() {
        val games = (1L..4L).associateWith { scores(jonathan to 5, anna to 9, bram to 9, cato to 9, daan to 1) }
        val drawing = MapDrawing(taste(games).map!!) { it.name }
        val dots = drawing.dots
        dots.forEachIndexed { index, one -> dots.drop(index + 1).forEach { assertTrue(hypot(one.x - it.x, one.y - it.y) > 30, "$one $it") } }
        dots.forEach { assertTrue(it.x in 0.0..drawing.width.toDouble() && it.y in 0.0..drawing.height.toDouble(), "$it") }
        assertEquals(3, drawing.lines.size)
        assertEquals(listOf(3), drawing.clouds.map { it.links.size })
        assertTrue(drawing.clouds.single().top - 44 > 0)
        assertFalse(drawing.hasGuesses)
    }

    @Test
    @Covers("statistics / Something for you")
    fun `suggests what people with the same taste love`() {
        val common = (1L..4L).associateWith { scores(anna to 7, bram to 7, cato to 2) }
        val ratings = common + mapOf(
            5L to scores(bram to 7), 6L to scores(cato to 10), 7L to scores(bram to 8, anna to 6),
            8L to scores(bram to 9, jonathan to 9), 9L to scores(bram to 10), 14L to scores(bram to 8),
        ) + (10L..13L).associateWith { scores(anna to 5, jonathan to 5) }
        val games = (1L..14L).map { game(it, status = if (it == 9L) Status.SOLD else Status.OWNED) }
        val mine = taste(ratings, games).of(anna)
        assertEquals(listOf(8L to 9, 14L to 8), mine.suggestions.map { it.game.id to it.score })
        assertEquals(setOf(jonathan, bram, cato), mine.compared.map { it.person }.toSet())
        assertEquals(3, mine.compared.size)
    }
}
