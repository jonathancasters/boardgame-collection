package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.plays.Play
import java.time.LocalDate
import java.time.YearMonth

/** So that one evening does not look like a busy month. */
private const val LOWEST_TOP = 5

data class Month(val month: YearMonth, val times: Int, val isToCome: Boolean)

/** A calendar year, with the months that are still to come. */
class Months(val year: Int, plays: List<Play>, today: LocalDate) {
    val all: List<Month> = (1..12).map { YearMonth.of(year, it) }.map { month ->
        Month(month, plays.filter { YearMonth.from(it.details.date) == month }.sumOf { it.details.times }, isToCome = month > YearMonth.from(today))
    }
    val top: Int = all.maxOf { it.times }.coerceAtLeast(LOWEST_TOP)
}

/** The years in which something was played, the newest first. */
fun yearsOf(plays: List<Play>): List<Int> = plays.map { it.details.date.year }.distinct().sortedDescending()

/** The newest, when somebody asks for a year in which nothing was played. Null when nothing was played at all. */
fun chosenYear(years: List<Int>, asked: Int?): Int? = asked?.takeIf { it in years } ?: years.firstOrNull()
