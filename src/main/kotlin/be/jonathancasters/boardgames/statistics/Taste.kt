package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.ratings.GameRatings
import be.jonathancasters.boardgames.ratings.LOVED
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** With fewer games in common, a comparison is a guess. */
const val GAMES_NEEDED = 4
private const val ALIKE = 1.25
private const val A_BIT_ALIKE = 2.0
private const val LIKED = 6
private const val STEPS = 300

/** In points, between groups that cannot be compared. */
private const val UNKNOWN = 3.0

enum class Likeness { VERY, A_BIT, NOT }

/** How far the scores of two people lie apart on average, in points. */
data class TasteMatch(val one: Person, val other: Person, val difference: Double, val gamesInCommon: Int, val bothLove: List<Game> = emptyList()) {
    val likeness get() = if (difference <= ALIKE) Likeness.VERY else if (difference <= A_BIT_ALIKE) Likeness.A_BIT else Likeness.NOT
    val isAlike get() = likeness == Likeness.VERY
    val isCertain get() = gamesInCommon >= GAMES_NEEDED
    val certainty get() = gamesInCommon.coerceAtMost(GAMES_NEEDED) / GAMES_NEEDED.toDouble()

    fun otherThan(person: Person): Person? = when (person.id) {
        one.id -> other
        other.id -> one
        else -> null
    }
}

/** Everyone who rated at least one of the same games, most alike first. */
fun compareTaste(ratings: Map<Game, GameRatings>): List<TasteMatch> {
    val scores: Map<Person, Map<Game, Int>> = ratings
        .flatMap { (game, ofGame) -> ofGame.all.map { Triple(it.person, game, it.opinion.score) } }
        .groupBy({ it.first }, { it.second to it.third })
        .mapValues { (_, scores) -> scores.toMap() }
    val people = scores.keys.sortedBy { it.id }
    return people.flatMapIndexed { index, one -> people.drop(index + 1).mapNotNull { match(one, scores.getValue(one), it, scores.getValue(it)) } }
        .sortedBy { it.difference }
}

private fun match(one: Person, scoresOfOne: Map<Game, Int>, other: Person, scoresOfOther: Map<Game, Int>): TasteMatch? {
    val both = scoresOfOne.keys intersect scoresOfOther.keys
    if (both.isEmpty()) return null
    return TasteMatch(
        one = one,
        other = other,
        difference = both.map { abs(scoresOfOne.getValue(it) - scoresOfOther.getValue(it)) }.average(),
        gamesInCommon = both.size,
        bothLove = both.filter { scoresOfOne.getValue(it) >= LOVED && scoresOfOther.getValue(it) >= LOVED }
            .sortedByDescending { scoresOfOne.getValue(it) + scoresOfOther.getValue(it) },
    )
}

data class Place(val person: Person, val x: Double, val y: Double)

data class Bond(val from: Place, val to: Place, val isCertain: Boolean)

/** People who agree, named after the game they rate highest together, if they like one. */
data class TasteGroup(val game: Game?, val places: List<Place>)

/** Only the distances between people mean something. Left, right, up and down do not. */
data class TasteMap(val places: List<Place>, val bonds: List<Bond>, val groups: List<TasteGroup>, val missing: List<Person>, val hasUnknownDistances: Boolean)

/** Null when no two people can be compared. */
fun drawTasteMap(everyone: List<Person>, matches: List<TasteMatch>, ratings: Map<Game, GameRatings>): TasteMap? {
    if (matches.isEmpty()) return null
    val comparable = comparableGroups(everyone, matches)
    val people = comparable.flatten()
    val places = comparable.map { placeByDifference(it, matches) }.reduce(::sideBySide).associateBy { it.person }
    return TasteMap(
        places = places.values.toList(),
        bonds = matches.filter { it.isAlike }
            .map { Bond(places.getValue(it.one), places.getValue(it.other), it.isCertain) },
        groups = named(peopleWhoAgree(people, matches), ratings).map { (game, group) -> TasteGroup(game, group.map(places::getValue)) },
        missing = everyone - people.toSet(),
        hasUnknownDistances = comparable.size > 1,
    )
}

/** Joins the two groups that are most alike, again and again, until the next two differ too much or need a guess. */
private fun peopleWhoAgree(people: List<Person>, matches: List<TasteMatch>): List<Set<Person>> {
    val certain = matches.filter { it.isCertain }.associate { setOf(it.one, it.other) to it.difference }
    fun differenceBetween(one: Set<Person>, other: Set<Person>): Double? {
        val differences = one.flatMap { a -> other.map { b -> certain[setOf(a, b)] } }
        return if (null in differences) null else differences.filterNotNull().average()
    }
    tailrec fun joined(groups: List<Set<Person>>): List<Set<Person>> {
        val (difference, one, other) = groups
            .flatMapIndexed { index, one -> groups.drop(index + 1).mapNotNull { other -> differenceBetween(one, other)?.let { Triple(it, one, other) } } }
            .minByOrNull { it.first } ?: return groups
        return if (difference > ALIKE) groups else joined(groups - setOf(one, other) + listOf(one + other))
    }
    return joined(people.map { setOf(it) }).filter { it.size > 1 }
}

/** The group with the best loved game chooses first, so no two groups have the same name. */
private fun named(groups: List<Set<Person>>, ratings: Map<Game, GameRatings>): List<Pair<Game?, Set<Person>>> {
    fun favouritesOf(group: Set<Person>): List<Pair<Game, Double>> = ratings
        .mapValues { (_, ofGame) -> ofGame.all.filter { it.person in group }.map { it.opinion.score } }
        .filterValues { it.size > 1 && it.average() >= LIKED }
        .map { (game, scores) -> game to scores.average() }.sortedByDescending { it.second }
    return groups.map { it to favouritesOf(it) }.sortedByDescending { (_, favourites) -> favourites.firstOrNull()?.second ?: 0.0 }
        .fold(emptyList()) { named, (group, favourites) ->
            named + (favourites.firstOrNull { (game) -> named.none { it.first == game } }?.first to group)
        }
}

/** Between two of these groups there is not a single comparison. Largest first. */
private fun comparableGroups(everyone: List<Person>, matches: List<TasteMatch>): List<List<Person>> {
    fun reachableFrom(person: Person): Set<Person> =
        generateSequence(setOf(person)) { known -> known + matches.filter { it.one in known || it.other in known }.flatMap { listOf(it.one, it.other) } }
            .zipWithNext().first { (before, after) -> before == after }.first
    return everyone.map(::reachableFrom).distinct().filter { it.size > 1 }.map { group -> everyone.filter { it in group } }.sortedByDescending { it.size }
}

private fun sideBySide(left: List<Place>, right: List<Place>): List<Place> {
    val shift = left.maxOf { it.x } - right.minOf { it.x } + UNKNOWN
    return left + right.map { it.copy(x = it.x + shift) }
}

/**
 * Multidimensional scaling: everyone keeps moving to where the people they can be compared with would want them.
 * A guess pulls less than a certain comparison.
 * It starts with a rough map from the two people who differ most, because a start at random can end with friends apart.
 */
private fun placeByDifference(people: List<Person>, matches: List<TasteMatch>): List<Place> {
    val comparisons: Map<Person, Map<Person, TasteMatch>> = people.associateWith { person ->
        matches.mapNotNull { match -> match.otherThan(person)?.let { it to match } }.toMap()
    }
    val furthest = matches.filter { it.one in people }.maxBy { it.difference }
    fun roughly(person: Person, corner: Person) =
        if (person == corner) 0.0 else comparisons.getValue(person).let { it[corner]?.difference ?: it.values.map(TasteMatch::difference).average() }

    val start = people.mapIndexed { index, person ->
        val angle = 2 * PI * index / people.size
        Place(person, roughly(person, furthest.one) + cos(angle) / 100, roughly(person, furthest.other) + sin(angle) / 100)
    }
    return generateSequence(start) { places -> places.map { moved(it, places, comparisons.getValue(it.person)) } }.elementAt(STEPS)
}

private fun moved(place: Place, places: List<Place>, comparisons: Map<Person, TasteMatch>): Place {
    val pulls = places.mapNotNull { other ->
        val match = comparisons[other.person] ?: return@mapNotNull null
        val distance = hypot(place.x - other.x, place.y - other.y).coerceAtLeast(1e-6)
        val x = other.x + (place.x - other.x) * match.difference / distance
        val y = other.y + (place.y - other.y) * match.difference / distance
        Triple(x, y, match.certainty)
    }
    val weight = pulls.sumOf { it.third }
    return place.copy(
        x = (place.x + pulls.sumOf { (x, _, certainty) -> x * certainty } / weight) / 2,
        y = (place.y + pulls.sumOf { (_, y, certainty) -> y * certainty } / weight) / 2,
    )
}
