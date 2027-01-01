package be.jonathancasters.boardgames.visits

import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.PlayCalendar
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Repository
import java.time.LocalDate
import java.time.YearMonth

private const val MONTHS = 12L

/** On how many days somebody came by in one month. */
data class Visits(val personId: Long, val month: YearMonth, val days: Int)

@Repository
class VisitCounter(private val db: JdbcClient, private val calendar: PlayCalendar) {

    /** The same day counts once. */
    fun count(person: Person) {
        val today = calendar.today()
        db.sql(
            """
            insert into visits (person_id, month, days, last_on) values (:person, :month, 1, :today)
            on conflict (person_id, month) do update set days = visits.days + 1, last_on = excluded.last_on where visits.last_on < excluded.last_on
            """,
        ).param("person", person.id).param("month", today.withDayOfMonth(1)).param("today", today).update()
    }

    /** Forgets what is too old, and the exact days of months that are over. */
    @Scheduled(cron = "\${app.visits-cleanup}")
    fun cleanUp() {
        db.sql("delete from visits where month < :oldest").param("oldest", oldest().atDay(1)).update()
        db.sql("update visits set last_on = null where last_on < :thisMonth").param("thisMonth", calendar.today().withDayOfMonth(1)).update()
    }

    fun all(): List<Visits> = db.sql("select person_id, month, days from visits where month >= :oldest order by month").param("oldest", oldest().atDay(1))
        .query { row, _ -> Visits(row.getLong("person_id"), YearMonth.from(row.getObject("month", LocalDate::class.java)), row.getInt("days")) }.list()

    /** This month is one of the twelve. */
    private fun oldest() = YearMonth.from(calendar.today()).minusMonths(MONTHS - 1)
}
