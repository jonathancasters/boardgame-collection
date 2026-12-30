package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.GameDetails
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class StatisticsPageTest : AppTest() {
    @Test
    @Covers("statistics / Friend opens the statistics")
    fun `only the owner sees statistics`() = assertEquals(403, browserOf(friend()).get("/statistics").status)

    @Test
    fun `explains what is missing at the start`() {
        val page = ownerBrowser().get("/statistics").contentAsString
        assertContains(page, "at least three people have rated three of the same games")
        assertContains(page, "0 is a gap")
    }

    @Test
    fun `shows every part once there is something to show`() {
        val owner = ownerBrowser()
        val phones = listOf("Anna", "Bram").map { browserOf(friend(it)) }
        listOf("Azul", "Root", "Coup").map { game(GameDetails(it, players = 2..4, weight = "2.0".toBigDecimal())) }.forEach { game ->
            owner.post("/games/$game/rating", "score" to "9")
            phones.forEach { it.post("/games/$game/rating", "score" to "5", "felt" to "HARD") }
            owner.post("/games/$game/plays", "date" to "2027-01-05", "players" to "${this.owner.id}")
        }
        friend("Cato")
        val page = owner.get("/statistics").contentAsString
        listOf("the same games: Cato", "<svg class=\"map\"", "Anna and Bram", "0.0 points apart", "9 against 5.0", "3.5 against 2.0", "Most played", "Most often at the table", "Gathering dust")
            .forEach { assertContains(page, it) }
    }
}
