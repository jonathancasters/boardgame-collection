package be.jonathancasters.boardgames

import org.springframework.stereotype.Component
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** Days as they are at the table, wherever the server thinks it is. */
@Component
class HomeCalendar(private val clock: Clock) {
    fun today(): LocalDate = dayOf(clock.instant())

    fun startOfToday(): Instant = startOf(today())

    fun dayOf(moment: Instant): LocalDate = atHome(moment).toLocalDate()

    companion object {
        private val home = ZoneId.of("Europe/Brussels")

        fun startOf(day: LocalDate): Instant = day.atStartOfDay(home).toInstant()

        fun atHome(moment: Instant): ZonedDateTime = moment.atZone(home)
    }
}
