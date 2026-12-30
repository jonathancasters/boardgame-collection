package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.ratings.GameRatings
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

const val GAMES_NEEDED = 3
private const val PEOPLE_NEEDED = 3
private const val ALIKE = 1.5
private const val STEPS = 300

/** How far the scores of two people lie apart on average, in points. */
data class TasteMatch(val one: Person, val other: Person, val difference: Double, val gamesInCommon: Int) {
    val isAlike get() = difference <= ALIKE
    val isCertain get() = gamesInCommon >= GAMES_NEEDED

    fun otherThan(person: Person): Person? = when (person.id) {
        one.id -> other
        other.id -> one
        else -> null
    }
}

/** Everyone who rated at least one of the same games. Only the certain ones say something about taste. */
fun compareTaste(ratings: Collection<GameRatings>): List<TasteMatch> {
    val scores = ratings.withIndex()
        .flatMap { (game, ofGame) -> ofGame.all.map { Triple(it.person, game, it.opinion.score) } }
        .groupBy({ it.first }, { it.second to it.third })
        .mapValues { (_, scores) -> scores.toMap() }
    val people = scores.keys.sortedBy { it.id }
    return people.flatMapIndexed { index, one ->
        people.drop(index + 1).mapNotNull { other ->
            val differences = scores.getValue(one).mapNotNull { (game, score) -> scores.getValue(other)[game]?.let { abs(it - score) } }
            if (differences.isEmpty()) null else TasteMatch(one, other, differences.average(), differences.size)
        }
    }.sortedBy { it.difference }
}

data class Place(val person: Person, val x: Double, val y: Double)

/** Only the distances between people mean something. Left, right, up and down do not. */
data class TasteMap(val places: List<Place>, val lines: List<Pair<Place, Place>>, val missing: List<Person>)

/** Null when there are too few people to compare. */
fun drawTasteMap(everyone: List<Person>, matches: List<TasteMatch>): TasteMap? {
    val people = largestComparableGroup(everyone, matches)
    if (people.size < PEOPLE_NEEDED) return null
    val places = placeByDifference(people, matches)
    fun placeOf(person: Person) = places.single { it.person == person }
    return TasteMap(
        places = places,
        lines = matches.filter { it.isAlike && it.one in people && it.other in people }.map { placeOf(it.one) to placeOf(it.other) },
        missing = everyone - people.toSet(),
    )
}

/** Two groups without a single comparison between them have no known distance, so they cannot share a map. */
private fun largestComparableGroup(everyone: List<Person>, matches: List<TasteMatch>): List<Person> {
    fun reachableFrom(person: Person): Set<Person> =
        generateSequence(setOf(person)) { known -> known + matches.filter { it.one in known || it.other in known }.flatMap { listOf(it.one, it.other) } }
            .zipWithNext().first { (before, after) -> before == after }.first
    val group = everyone.map(::reachableFrom).maxByOrNull { it.size }.orEmpty()
    return everyone.filter { it in group }
}

/**
 * Multidimensional scaling: everyone keeps moving to where the people they can be compared with would want them.
 * It starts with a rough map from the two people who differ most, because a start at random can end with friends apart.
 */
private fun placeByDifference(people: List<Person>, matches: List<TasteMatch>): List<Place> {
    val differences = (matches.map { Triple(it.one, it.other, it.difference) } + matches.map { Triple(it.other, it.one, it.difference) })
        .groupBy({ it.first }, { it.second to it.third }).mapValues { it.value.toMap() }
    val furthest = matches.filter { it.one in people }.maxBy { it.difference }
    fun roughly(person: Person, corner: Person) =
        if (person == corner) 0.0 else differences.getValue(person)[corner] ?: differences.getValue(person).values.average()

    val start = people.mapIndexed { index, person ->
        val angle = 2 * PI * index / people.size
        Place(person, roughly(person, furthest.one) + cos(angle) / 100, roughly(person, furthest.other) + sin(angle) / 100)
    }
    return generateSequence(start) { places -> places.map { moved(it, places, differences.getValue(it.person)) } }.elementAt(STEPS)
}

private fun moved(place: Place, places: List<Place>, differences: Map<Person, Double>): Place {
    val wishes = places.mapNotNull { other ->
        val difference = differences[other.person] ?: return@mapNotNull null
        val distance = hypot(place.x - other.x, place.y - other.y).coerceAtLeast(1e-6)
        (other.x + (place.x - other.x) * difference / distance) to (other.y + (place.y - other.y) * difference / distance)
    }
    return place.copy(
        x = (place.x + wishes.map { it.first }.average()) / 2,
        y = (place.y + wishes.map { it.second }.average()) / 2,
    )
}
