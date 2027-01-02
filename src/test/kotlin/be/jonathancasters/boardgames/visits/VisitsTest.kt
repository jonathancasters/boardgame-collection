package be.jonathancasters.boardgames.visits

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import org.springframework.beans.factory.annotation.Autowired
import java.time.Duration
import java.time.YearMonth
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class VisitsTest : AppTest() {
    @Autowired
    lateinit var visits: VisitCounter

    @Test
    @Covers("visits / Twice on one day", "visits / Friend or only me", "visits / Friend looks")
    fun `the owner sees on how many days his friends came by`() {
        val anna = browserOf(friend("Anna"))
        friend("Bram")
        clock.forward(Duration.ofHours(2))
        anna.get("/")
        assertEquals(listOf(1), visits.all().map { it.days })
        clock.forward(Duration.ofDays(1))
        repeat(2) { anna.get("/") }

        val page = ownerBrowser().get("/statistics/collection").contentAsString.substringAfter("Who drops by?")
        listOf("One friend came by this month.", "You yourself: 1.", "Not in that time: Bram.").forEach { assertContains(page, it) }
        assertContains(page, Regex("Anna</span>.*<b>2</b>"))
        assertFalse("drops by" in anna.get("/statistics").contentAsString)
    }

    @Test
    @Covers("visits / Long ago")
    fun `keeps twelve months`() {
        val anna = friend("Anna")
        val start = YearMonth.from(clock.instant().atZone(clock.zone))
        repeat(13) {
            visits.count(anna)
            clock.forward(Duration.ofDays(1))
            visits.count(anna)
            clock.forward(Duration.ofDays(30))
        }
        visits.count(anna)
        visits.cleanUp()
        val months = visits.all().map { it.month }.distinct()
        assertEquals(12, months.size)
        assertFalse(start in months)
        assertEquals(months.size to 1, db.sql("select count(*), count(last_on) from visits").query { row, _ -> row.getInt(1) to row.getInt(2) }.single())
    }

    @Test
    fun `just after midnight is another day`() {
        val brussels = ZoneId.of("Europe/Brussels")
        val midnight = clock.instant().atZone(brussels).toLocalDate().plusDays(1).atStartOfDay(brussels).toInstant()
        clock.forward(Duration.between(clock.instant(), midnight) - Duration.ofMinutes(10))
        val anna = browserOf(friend("Anna"))
        clock.forward(Duration.ofMinutes(20))
        anna.get("/")
        assertEquals(2, visits.all().sumOf { it.days })
    }
}
