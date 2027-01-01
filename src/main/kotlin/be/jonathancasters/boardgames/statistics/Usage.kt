package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.visits.Visits
import java.time.YearMonth

/** Who uses the app. Only for the owner, whose own days stand apart. */
class Usage(visits: List<Visits>, people: List<Person>, invited: Set<Long>, thisMonth: YearMonth) {
    private val days = visits.groupBy { it.personId }.mapValues { (_, months) -> months.sumOf { it.days } }
    private val everyone = people.map { Count(it, days[it.id] ?: 0) }

    val friends: List<Count<Person>> = everyone.filter { it.of is Friend && it.number > 0 }.sortedByDescending { it.number }
    val absent: List<Person> = everyone.filter { it.number == 0 && it.of.id in invited }.map { it.of }
    val ownDays: Int = everyone.filter { it.of.isOwner }.sumOf { it.number }
    val friendsThisMonth: Int = visits.count { visit -> visit.month == thisMonth && friends.any { it.of.id == visit.personId } }
    val since: YearMonth? = visits.minOfOrNull { it.month }
}
