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
        assertContains(page, "As soon as two people rate the same game")
        assertContains(page, "0 is a gap")
    }

    @Test
    @Covers("statistics / Owner chooses someone", "statistics / Friend looks at the map")
    fun `the owner compares anyone, and friends only themselves`() {
        val (azul, root) = game("Azul") to game("Root")
        val (anna, bram) = friend("Anna") to friend("Bram")
        val (owner, phone) = ownerBrowser() to browserOf(anna)
        listOf(owner to 8, phone to 9, browserOf(bram) to 5).forEach { (browser, score) -> browser.post("/games/$azul/rating", "score" to "$score") }
        listOf(owner, phone).forEach { it.post("/games/$root/rating", "score" to "9") }

        fun othersNextTo(page: String, start: String) =
            Regex("<b>(\\w+)</b>").findAll(page.substringAfter(start).substringBefore("</section>")).map { it.groupValues[1] }.toList()
        val forOwner = owner.get("/statistics").contentAsString
        assertEquals(listOf("Jonathan", "Bram"), othersNextTo(forOwner, "id=\"taste-${anna.id}\""))
        assertEquals(listOf("Jonathan", "Anna"), othersNextTo(forOwner, "id=\"taste-${bram.id}\""))
        listOf("Bram and the others", "still a guess, 2 of 3 games", "both love Root, Azul", "href=\"#taste-${bram.id}\"").forEach { assertContains(forOwner, it) }

        val forAnna = phone.get("/statistics").contentAsString
        assertEquals(listOf("Jonathan", "Bram"), othersNextTo(forAnna, "class=\"tastes\""))
        listOf("#taste-", "Bram and the others").forEach { assertFalse(it in forAnna, it) }
    }

    @Test
    fun `shows every part once there is something to show`() {
        val owner = ownerBrowser()
        val phones = listOf("Anna", "Bram").map { browserOf(friend(it)) }
        listOf("Azul", "Root", "Coup").map { game(GameDetails(it, players = 2..4, complexity = "2.0".toBigDecimal())) }.forEach { game ->
            owner.post("/games/$game/rating", "score" to "9")
            phones.forEach { it.post("/games/$game/rating", "score" to "6", "felt" to "CHALLENGING") }
            owner.post("/games/$game/plays", "date" to "2027-01-05", "minutes" to "60", "players" to "${this.owner.id}")
        }
        owner.post("/games/${games.all().first().id}/plays", "date" to "2027-01-05", "minutes" to "5")
        game("Pandemic")
        browserOf(friend("Daan")).post("/games/${game("Dixit")}/rating", "score" to "3")
        phones.first().let { anna -> anna.post("/games/${game("Only Anna")}/rating", "score" to "10"); assertContains(anna.get("/statistics").contentAsString, "Your hidden gems") }
        friend("Cato")
        val page = owner.get("/statistics").contentAsString
        listOf("Jonathan at the table", "somebody else rated too: Cato", "<svg class=\"map\"", "Team Azul", "Anna and the others", "0.0 points apart", "9 against 6.0", "3.5 against 2.0", "Most played", "Most often at the table", "Gathering dust", "Your 2027", "3h05", "Not tried yet")
            .forEach { assertContains(page, it) }
    }
}
