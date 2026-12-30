package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.GameDetails
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class StatisticsPageTest : AppTest() {
    @Test
    @Covers("statistics / Friend opens the statistics", "statistics / Nothing rated yet", "statistics / Someone who never rated")
    fun `a friend sees their own part and the map, and nothing meant for the owner`() {
        val owner = ownerBrowser()
        val (anna, bram) = friend("Anna") to friend("Bram")
        val phone = browserOf(anna)
        assertContains(phone.get("/statistics").contentAsString, "Rate your first game")

        val games = listOf("Azul", "Root", "Coup").map { game(GameDetails(it, complexity = "2.0".toBigDecimal())) }
        games.forEach { game -> listOf(phone, browserOf(bram), owner).forEach { it.post("/games/$game/rating", "score" to "8", "felt" to "CHALLENGING") } }
        owner.post("/games/${games[0]}/plays", "date" to "2027-01-05", "times" to "7", "players" to "${bram.id}")

        val dixit = game("Dixit")
        browserOf(bram).post("/games/$dixit/rating", "score" to "9")
        owner.post("/games/${games[1]}/plays", "date" to "2027-01-05", "times" to "2", "players" to "${anna.id}")
        friend("Someone who only plays")
        friend("Bram Hidden")
        assertContains(browserOf(friend("Cato")).get("/statistics").contentAsString, "You’re not on the map yet")

        val page = phone.get("/statistics").contentAsString
        listOf("Anna at the table", "Your favourite games so far", "<svg class=\"map\"", "You and the others", ">Bram<", "You joined 2 times", "Bram gave it a 9").forEach { assertContains(page, it) }
        listOf(" and Bram", "Most played", "Most often at the table", "More complex than it looks", "Gathering dust", "Who is the strictest", "times played", ">7<", "Someone")
            .forEach { assertFalse(it in page, it) }
    }

    @Test
    fun `explains what is missing at the start`() {
        val page = ownerBrowser().get("/statistics").contentAsString
        assertContains(page, "they need to have rated 3 of the same games")
        assertContains(page, "0 is a gap")
    }

    @Test
    @Covers("statistics / One game in common")
    fun `shows how many games two people still need`() {
        val (azul, root) = game("Azul") to game("Root")
        val owner = ownerBrowser()
        val (anna, bram) = browserOf(friend("Anna")) to browserOf(friend("Bram"))
        listOf(owner, anna, bram).forEach { it.post("/games/$azul/rating", "score" to "8") }
        listOf(anna, bram).forEach { it.post("/games/$root/rating", "score" to "8") }

        fun progress(page: String) = Regex("<span>([^<]*)</span>\\s*<span[^>]*class=\"steps\".*?<b>(.*?)</b>", RegexOption.DOT_MATCHES_ALL)
            .findAll(page).map { "${it.groupValues[1]}: ${it.groupValues[2]}" }.toList()
        assertEquals(
            listOf("Anna and Bram: 2 of 3 games", "Jonathan and Anna: 1 of 3 games", "Jonathan and Bram: 1 of 3 games"),
            progress(owner.get("/statistics").contentAsString),
        )
        assertEquals(listOf("Bram: 2 of 3 games", "Jonathan: 1 of 3 games"), progress(anna.get("/statistics").contentAsString))
    }

    @Test
    fun `shows every part once there is something to show`() {
        val owner = ownerBrowser()
        val phones = listOf("Anna", "Bram").map { browserOf(friend(it)) }
        listOf("Azul", "Root", "Coup").map { game(GameDetails(it, players = 2..4, complexity = "2.0".toBigDecimal())) }.forEach { game ->
            owner.post("/games/$game/rating", "score" to "9")
            phones.forEach { it.post("/games/$game/rating", "score" to "5", "felt" to "CHALLENGING") }
            owner.post("/games/$game/plays", "date" to "2027-01-05", "players" to "${this.owner.id}")
        }
        friend("Cato")
        val page = owner.get("/statistics").contentAsString
        listOf("Jonathan at the table", "the same games: Cato", "<svg class=\"map\"", "Anna and Bram", "0.0 points apart", "9 against 5.0", "3.5 against 2.0", "Most played", "Most often at the table", "Gathering dust")
            .forEach { assertContains(page, it) }
    }
}
