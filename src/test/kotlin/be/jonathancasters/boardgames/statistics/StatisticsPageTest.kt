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
    @Covers("statistics / Friend opens the statistics", "statistics / Nothing rated yet", "statistics / Someone who never rated", "statistics / Page about the collection")
    fun `a friend sees their own part and the map, and nothing meant for the owner`() {
        val owner = ownerBrowser()
        val (anna, bram) = friend("Anna") to friend("Bram")
        val phone = browserOf(anna)
        assertContains(phone.get("/statistics").contentAsString, "Rate your first game")

        val games = listOf("Azul", "Root", "Coup", "Uno").map { game(GameDetails(it, complexity = "2.0".toBigDecimal())) }
        games.forEach { game -> listOf(phone, browserOf(bram), owner).forEach { it.post("/games/$game/rating", "score" to "8", "felt" to "CHALLENGING") } }
        owner.post("/games/${games[0]}/plays", "date" to "2027-01-05", "times" to "7", "players" to "${bram.id}")

        val dixit = game("Dixit")
        browserOf(bram).post("/games/$dixit/rating", "score" to "9")
        owner.post("/games/${games[1]}/plays", "date" to "2027-01-05", "times" to "2", "players" to "${anna.id}")
        friend("Someone who only plays")
        friend("Bram Hidden")
        assertContains(browserOf(friend("Cato")).get("/statistics").contentAsString, "You’re not on the map yet")

        val page = phone.get("/statistics").contentAsString
        listOf("That’s so you", "Your favourite games so far", "<svg class=\"map\"", "You and the others", ">Bram<", "Your 2027", "Bram gave it a 9").forEach { assertContains(page, it) }
        listOf(" and Bram", "The collection", "Most often at the table", ">7<", "Someone")
            .forEach { assertFalse(it in page, it) }
        assertEquals(403, phone.get("/statistics/collection").status)
    }

    @Test
    fun `explains what is missing at the start`() {
        val page = ownerBrowser().get("/statistics").contentAsString
        assertContains(page, "As soon as two people rate the same game")
        assertContains(ownerBrowser().get("/statistics/collection").contentAsString, "0 is a gap")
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
        listOf("Bram and the others", "still a guess, 2 of 4 games", "both love Root, Azul", "href=\"#taste-${bram.id}\"").forEach { assertContains(forOwner, it) }

        val forAnna = phone.get("/statistics").contentAsString
        assertEquals(listOf("Jonathan", "Bram"), othersNextTo(forAnna, "class=\"tastes\""))
        listOf("#taste-", "Bram and the others").forEach { assertFalse(it in forAnna, it) }
    }

    @Test
    fun `shows every part once there is something to show`() {
        val owner = ownerBrowser()
        val me = this.owner.id
        val phones = listOf("Anna", "Bram").map { browserOf(friend(it)) }
        (1..5).map { game(GameDetails("Tiles $it", players = 2..4, complexity = "2.0".toBigDecimal())) }.forEach { game ->
            filed(game, setOf("Puzzle"), setOf("Tile Placement"))
            owner.post("/games/$game/rating", "score" to "9")
            phones.forEach { it.post("/games/$game/rating", "score" to "6", "felt" to "CHALLENGING") }
            owner.post("/games/$game/plays", "date" to "2027-01-05", "times" to "2", "minutes" to "36", "players" to "$me")
        }
        (1..2).map { game("Dice $it") }.forEach { filed(it, setOf("Dice"), setOf("Dice Rolling")); owner.post("/games/$it/rating", "score" to "3") }
        owner.post("/games/${games.all().first { it.name == "Tiles 1" }.id}/plays", "date" to "2027-01-05", "minutes" to "5")
        val pandemic = game("Pandemic")
        filed(pandemic, mechanisms = setOf("Tile Placement"))
        phones.first().post("/games/$pandemic/interest")
        browserOf(friend("Daan")).post("/games/${game("Dixit")}/rating", "score" to "3")
        phones.first().let { anna -> anna.post("/games/${game("Only Anna")}/rating", "score" to "10"); assertContains(anna.get("/statistics").contentAsString, "Your hidden gems") }
        friend("Cato")

        val mine = owner.get("/statistics").contentAsString
        listOf(
            "somebody else rated too: Cato", "<svg class=\"map\"", "Team Tiles 1", "Anna and the others", "nearly the same taste", "a different taste", "You 9, the others 6.0 (2 people)",
            "Your 2027", "3h05", "Month by month", "Not tried yet", "Tile Placement", "Puzzle", "9.0", "5 games",
        ).forEach { assertContains(mine, it, message = it) }
        val collection = owner.get("/statistics/collection").contentAsString
        listOf("asked by Anna", "3.5 against 2.0", "3.0 milder", "1.5 stricter", "Played in 2027", "Most often at the table", "You mostly play on your own", "5 of 5", "games are missing here")
            .forEach { assertContains(collection, it, message = it) }
    }
}
