package be.jonathancasters.boardgames.nights

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.OtherGames
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.Competed
import be.jonathancasters.boardgames.plays.Ended
import be.jonathancasters.boardgames.plays.Ending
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

/** Today is 10 January 2027. */
class NightWinnersTest : AppTest() {
    @Autowired
    lateinit var nights: GameNights

    @Autowired
    lateinit var plays: Plays

    @Autowired
    lateinit var otherGames: OtherGames

    private val anna by lazy { friend("Anna") }
    private val bram by lazy { friend("Bram") }
    private val cato by lazy { friend("Cato") }

    private fun plan(vararg guests: Friend): Long {
        anna; bram; cato
        return nights.plan(NightDetails(LocalDate.of(2027, 1, 15), null, null, null, guests.map { it.id }.toSet()))
    }

    private fun play(game: Long, day: Int, result: PlayResult, vararg players: Person) {
        val play = plays.add(game, PlayDetails(LocalDate.of(2027, 1, day), playerIds = players.map { it.id }.toSet()))
        plays.finish(plays.find(play)!!, Ended(result, others = 0, lowestWins = null))
    }

    /** The first of them wins. */
    private fun won(game: Long, day: Int, vararg players: Person) =
        play(game, day, Competed(players.mapIndexed { index, player -> player.id to Standing(index + 1, 90 - index) }.toMap()), *players)

    private fun see(night: Long, person: Person, part: String) =
        (if (person is Friend) browserOf(person) else ownerBrowser()).get("/nights/$night").contentAsString
            .substringAfter("id=\"$part\"", "").substringBefore("</section>").replace(Regex("<[^>]+>"), "").replace(Regex("\\s+"), " ")

    @Test
    @Covers("game-nights / Revenge", "game-nights / Stays at home")
    fun `the list tells who of the group won`() {
        val azul = game()
        val night = plan(anna, bram, cato)
        nights.propose(nights.find(night)!!, azul)
        assertFalse("Of you" in see(night, anna, "voting"))
        won(azul, 2, bram, anna)
        won(azul, 3, bram, anna)
        won(azul, 4, anna, bram)
        assertContains(see(night, owner, "voting"), "Of you, Anna won last, Bram most often (2 of 3)")
        assertContains(see(night, anna, "voting"), "You won last, Bram most often")

        browserOf(bram).post("/nights/$night/answer", "answer" to "NO")
        assertFalse("Of you" in see(night, anna, "voting"))
    }

    @Test
    @Covers("game-nights / Other people", "game-nights / Winner who is not there")
    fun `only what the group played counts`() {
        val azul = game()
        val night = plan(anna, bram)
        nights.propose(nights.find(night)!!, azul)
        won(azul, 2, cato, anna)
        assertFalse("crown" in ownerBrowser().get("/nights/$night").contentAsString.substringAfter("id=\"voting\""))
        won(azul, 3, bram, anna)
        won(azul, 4, cato, anna, bram)
        val seen = see(night, owner, "voting")
        assertContains(seen, "Of you, Bram won last")
        assertFalse("Cato" in seen)
    }

    @Test
    @Covers("game-nights / Three people")
    fun `with few people, the history does not tell who lost`() {
        val azul = game()
        val night = plan(anna, bram)
        nights.propose(nights.find(night)!!, azul)
        won(azul, 2, owner, anna)
        assertContains(see(night, anna, "voting"), "Of you, Jonathan won last")
        assertFalse("Jonathan" in see(night, bram, "voting"))
    }

    @Test
    fun `a game that is played together shows how often it was beaten`() {
        val pandemic = game("Pandemic")
        val night = plan(anna)
        nights.propose(nights.find(night)!!, pandemic)
        play(pandemic, 2, Together(Ending.LOST), owner, anna)
        assertContains(see(night, anna, "voting"), "Not beaten yet")
        play(pandemic, 3, Together(Ending.WON), owner, anna)
        assertContains(see(night, anna, "voting"), "Beaten 1 of 2")
    }

    @Test
    @Covers("game-nights / The morning after")
    fun `after the evening everyone sees what was played and who won`() {
        val (azul, root) = game() to game("Root")
        val night = plan(anna, bram, cato)
        clock.forward(Duration.ofDays(6))
        assertEquals("", see(night, anna, "played"))
        won(azul, 15, bram, anna)
        play(root, 15, Together(Ending.WON), owner, cato)
        won(azul, 14, anna, bram)
        won(azul, 15, owner, friend("Daan"))

        assertContains(see(night, cato, "played"), "What we played Azul Winner: Bram Root Beat the game")
        assertFalse("Anna" in see(night, cato, "played") || "Daan" in see(night, cato, "played"))
        assertContains(see(night, anna, "played"), "Bram 90 2. Anna 89")

        val heat = otherGames.add("Heat of a neighbour", null).id
        won(heat, 15, anna, owner)
        assertEquals(listOf(true, false), listOf(anna, cato).map { "Heat" in see(night, it, "played") })
        assertContains(ownerBrowser().get("/nights/$night").contentAsString, "/plays/new?date=2027-01-15&amp;players=${owner.id}")
    }
}
