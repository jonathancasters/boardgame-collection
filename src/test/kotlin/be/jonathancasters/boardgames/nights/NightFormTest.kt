package be.jonathancasters.boardgames.nights

import arrow.core.left
import arrow.core.right
import be.jonathancasters.boardgames.people.Friend
import java.time.LocalDate
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class NightFormTest {
    private val anna = Friend(2, "Anna", null)
    private val today = LocalDate.of(2027, 1, 10)
    private val filledIn = NightForm("2027-01-15", "20:00", " Bij  mij ", "Breng chips mee ", setOf(2, 99))

    private fun check(form: NightForm, current: GameNight? = null) = form.toDetails(listOf(anna), today, current)

    @Test
    fun `cleans what was typed`() {
        assertEquals(NightDetails(LocalDate.of(2027, 1, 15), LocalTime.of(20, 0), "Bij mij", "Breng chips mee", setOf(2)).right(), check(filledIn))
        assertEquals(NightDetails(today, null, null, null, setOf(2)).right(), check(NightForm("$today", "", " ", "\u200B", setOf(2))))
    }

    @Test
    fun `names what is wrong`() {
        mapOf(
            filledIn.copy(date = "") to NightProblem.DATE_INVALID,
            filledIn.copy(date = "2032-01-10") to NightProblem.DATE_INVALID,
            filledIn.copy(date = "2027-01-09") to NightProblem.IN_PAST,
            filledIn.copy(time = "25:00") to NightProblem.TIME_INVALID,
            filledIn.copy(place = "x".repeat(51)) to NightProblem.PLACE_TOO_LONG,
            filledIn.copy(note = "x".repeat(301)) to NightProblem.NOTE_TOO_LONG,
            filledIn.copy(guests = setOf(99)) to NightProblem.NOBODY_INVITED,
        ).forEach { (form, problem) -> assertEquals(problem.left(), check(form)) }
    }

    @Test
    fun `a night that is over keeps its day`() {
        val past = GameNight(1, LocalDate.of(2027, 1, 8), null, null, null, listOf(Guest(anna, null)), emptyMap())
        assertEquals(past.date, check(NightForm(past), past).getOrNull()?.date)
        assertEquals(NightProblem.IN_PAST.left(), check(NightForm(past).copy(date = "2027-01-09"), past))
    }
}
