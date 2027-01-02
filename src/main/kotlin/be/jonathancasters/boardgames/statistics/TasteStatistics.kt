package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.people.Person

/** Who likes what, and who has the same taste. */
class TasteStatistics(private val counted: Counted, people: List<Person>) {
    private val matches: List<TasteMatch> = compareTaste(counted.ratings)
    val map: TasteMap? = drawTasteMap(people, matches, counted.ratings)

    fun comparedWith(person: Person): List<Compared> = compared(person, matches)

    fun of(person: Person, bggScores: Map<Int, Double> = emptyMap()) = MyStatistics(person, counted, matches, bggScores)
}
