package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.Competed
import be.jonathancasters.boardgames.plays.Ended
import be.jonathancasters.boardgames.plays.Ending
import be.jonathancasters.boardgames.plays.Play
import be.jonathancasters.boardgames.plays.PlayDetails
import be.jonathancasters.boardgames.plays.PlayResult
import be.jonathancasters.boardgames.plays.Plays
import be.jonathancasters.boardgames.plays.Standing
import be.jonathancasters.boardgames.plays.Together
import org.springframework.beans.factory.annotation.Autowired
import java.time.Duration
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class VictoriesTest {
    private val jonathan = Owner(1, "Jonathan", null)
    private val anna = Friend(2, "Anna", null)
    private val bram = Friend(3, "Bram", null)
    private val cato = Friend(4, "Cato", null)
    private val daan = Friend(5, "Daan", null)
    private val people = listOf(jonathan, anna, bram, cato, daan)

    private fun play(result: PlayResult?, vararg players: Person, others: Int = 0, game: Long = 7) =
        Play(0, game, PlayDetails(LocalDate.of(2027, 1, 2), playerIds = players.map { it.id }.toSet()), others = others, result = result)

    private fun won(vararg winners: Person, othersWon: Int = 0) = Competed(winners.associate { it.id to Standing(1) }, othersWon)

    private fun List<Ranked>.short() = map { "${it.place} ${it.wins.person.name} ${it.wins.won}/${it.wins.of}" }

    private fun List<Ranked>.ratios() = associate { it.wins.person.name to it.wins.ratio }

    @Test
    @Covers("statistics / Most wins", "statistics / Nobody is named as a loser")
    fun `friends see the podium and themselves`() {
        val plays = List(5) { play(won(bram), bram, daan) } + List(15) { play(won(jonathan), bram, jonathan) } +
            List(4) { play(won(anna), anna, daan) } + List(4) { play(won(anna), anna, cato) } + play(won(cato), cato, daan)
        val victories = Victories(plays, people)
        assertEquals(listOf("1 Jonathan 15/15", "2 Anna 8/8", "3 Bram 5/20"), victories.mostWins(anna).short())
        assertEquals("4 Cato 1/5", victories.mostWins(cato).short().last())
        assertEquals("5 Daan 0/10", victories.mostWins(daan).short().last())
        assertEquals(5, victories.mostWins(jonathan).size)
        assertFalse("Daan" in victories.bestRatio(anna).ratios())
        assertFalse("Daan" in victories.bestRatio(daan).ratios(), "nobody hears that they do worse than luck")
        assertEquals(0.0, victories.bestRatio(jonathan).ratios()["Daan"])
    }

    @Test
    fun `equal wins share a place`() =
        assertEquals(listOf("1 Anna 1/1", "1 Bram 1/1"), Victories(listOf(play(won(anna), anna, others = 1), play(won(bram), bram, others = 1)), people).mostWins(anna).short())

    @Test
    @Covers("statistics / Big tables are harder")
    fun `the ratio counts how hard it was`() {
        val duels = List(16) { play(won(if (it < 8) bram else daan), bram, daan) }
        val bigTables = List(12) { if (it < 4) play(won(anna), anna, others = 5) else play(won(othersWon = 1), anna, others = 5) }
        assertEquals(mapOf("Anna" to 2.0, "Bram" to 1.0, "Daan" to 1.0), Victories(duels + bigTables, people).bestRatio(cato).ratios())

        val fives = List(15) { play(won(if (it < 3) anna else bram), anna, bram, cato, daan, others = 1) }
        assertEquals(1.0, Victories(fives, people).bestRatio(cato).ratios()["Anna"], "not just below one")

        val teams = List(10) { play(won(anna, bram), anna, bram, cato, daan) }
        assertEquals(2.0, Victories(teams, people).bestRatio(anna).ratios()["Anna"])
        assertEquals(emptyList(), Victories(teams.drop(1), people).bestRatio(anna))
    }

    @Test
    fun `playing alone, without a winner or against the game does not count`() =
        assertEquals(true, Victories(listOf(play(won(anna), anna), play(null, anna, bram), play(Together(Ending.WON), anna, bram)), people).isEmpty)

    @Test
    @Covers("statistics / How many times did I win", "statistics / Too early")
    fun `what somebody won`() {
        val plays = List(8) { play(if (it < 3) won(anna) else won(bram), anna, bram, cato, daan, game = if (it < 2) 1 else 2) }
        val wins = MyWins(anna, plays + play(Together(Ending.WON), anna, bram) + play(Together(Ending.LOST), anna) + play(Together(Ending.SCORED), anna, bram))
        assertEquals(3 to 8, wins.wins?.let { it.won to it.of })
        assertEquals(2.0, wins.byLuck)
        assertEquals(MyWins.BestGame(1, 2, 2), wins.bestGame)
        assertEquals(1 to 2, wins.beaten to wins.againstTheGame)

        assertNull(MyWins(bram, List(6) { play(won(anna), anna, bram) }).byLuck)
        val first = MyWins(anna, plays.take(1))
        assertEquals(listOf(1, null, null), listOf(first.wins?.won, first.byLuck, first.bestGame))
        assertEquals(true, MyWins(jonathan, plays).isEmpty)
    }
}

class RankingPageTest : AppTest() {
    @Autowired
    lateinit var plays: Plays

    private fun won(game: Long, date: LocalDate, winner: Person, other: Person) {
        val play = plays.add(game, PlayDetails(date, playerIds = setOf(winner.id, other.id)))
        plays.finish(plays.find(play)!!, Ended(Competed(mapOf(winner.id to Standing(1, isGiven = true), other.id to Standing())), others = 0, lowestWins = null))
    }

    private fun textOf(person: Person, part: String, address: String = "/statistics") = (if (person is Friend) browserOf(person) else ownerBrowser()).get(address).contentAsString
        .substringAfter("id=\"$part\"", "").substringBefore("</section>").replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ")

    @Test
    @Covers("statistics / New year", "statistics / Too few plays", "statistics / Friend opens the statistics")
    fun `each year starts again, with all years next to it`() {
        val (anna, bram) = friend("Anna") to friend("Bram")
        val cato = friend("Cato")
        val azul = game()
        assertEquals("", textOf(cato, "ranking"))
        (1..9).forEach { won(azul, LocalDate.of(2027, 1, it), bram, anna) }
        val first = textOf(cato, "ranking")
        assertContains(first, "2027 so far Most wins 1 B Bram 9 of 9")
        assertContains(first, "Nobody yet. You need ten plays")
        assertFalse("All time" in first || "Anna" in first)

        clock.forward(Duration.ofDays(365))
        won(azul, LocalDate.of(2028, 1, 3), anna, bram)
        val second = textOf(cato, "ranking")
        assertContains(second, "2028 so far Most wins 1 A Anna 1 of 1")
        assertContains(second, "All time Most wins 1 B Bram 9 of 10 2 A Anna 1 of 10 Best ratio 1 B Bram 1.8×")
        assertContains(textOf(cato, "ranking", "/statistics?year=2027"), "2027 Most wins 1 B Bram 9 of 9")

        assertContains(textOf(bram, "wins"), "9 of 10 plays won With luck alone, you would win about 5. Of all years, and plays with a winner. You win most often at Azul (9 of 10)")
        assertNull(textOf(cato, "wins").ifEmpty { null })
    }
}
