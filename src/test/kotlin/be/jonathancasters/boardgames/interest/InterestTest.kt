package be.jonathancasters.boardgames.interest

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.Status
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.PlayDetails
import be.jonathancasters.boardgames.plays.Plays
import org.springframework.beans.factory.annotation.Autowired
import java.time.Duration
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class InterestTest : AppTest() {
    @Autowired
    lateinit var interests: Interests

    @Autowired
    lateinit var plays: Plays

    private val today = LocalDate.of(2027, 1, 10)

    private fun askedFor(game: Long) = interests.perGame()[game].orEmpty().map { it.name }

    private fun play(game: Long, vararg players: Person, date: LocalDate = today): Long {
        clock.forward(Duration.ofMinutes(5))
        return plays.add(game, PlayDetails(date, playerIds = players.map { it.id }.toSet())).also { clock.forward(Duration.ofMinutes(5)) }
    }

    @Test
    @Covers("play-interest / I want to play this", "play-interest / Changed her mind")
    fun `a friend asks for a game and changes her mind`() {
        val root = game("Root")
        val anna = browserOf(friend("Anna"))
        assertContains(anna.get("/games/$root").contentAsString, "I want to play this")
        assertEquals("/games/$root", anna.post("/games/$root/interest").redirectedUrl)
        assertContains(anna.get("/games/$root").contentAsString, "Jonathan sees it when choosing a game")
        assertContains(anna.get("/statistics").contentAsString.substringAfter("You’d like to play"), "Root</a>")

        assertEquals("/games/$root", anna.post("/games/$root/interest/remove").redirectedUrl)
        assertContains(anna.get("/games/$root").contentAsString, "I want to play this")
        assertFalse("You’d like to play" in anna.get("/statistics").contentAsString)
    }

    @Test
    @Covers("play-interest / Played together", "play-interest / An older play", "play-interest / Once more")
    fun `a later play answers it`() {
        val root = game("Root")
        val (anna, bram) = friend("Anna") to friend("Bram")
        interests.show(anna, root)
        interests.show(bram, root)
        play(root, anna, date = today.minusDays(7))
        play(game("Azul"), anna)
        assertEquals(listOf("Anna", "Bram"), askedFor(root))

        val played = play(root, anna)
        assertEquals(listOf("Bram"), askedFor(root))
        plays.delete(played)
        assertEquals(listOf("Anna", "Bram"), askedFor(root))

        play(root, anna, owner)
        interests.show(anna, root)
        assertEquals(listOf("Bram", "Anna"), askedFor(root))
    }

    @Test
    fun `a play without players answers only the owner`() {
        val root = game("Root")
        interests.show(owner, root)
        interests.show(friend("Anna"), root)
        play(root)
        assertEquals(listOf("Anna"), askedFor(root))
    }

    @Test
    @Covers("play-interest / Owner looks", "play-interest / Friend looks")
    fun `only the owner sees who asked`() {
        val root = game(GameDetails("Root", players = 1..4))
        val (anna, bram) = friend("Anna Peeters") to friend("Bram")
        interests.show(anna, root)
        interests.show(bram, root)
        val me = ownerBrowser()
        assertContains(me.get("/games/$root").contentAsString, "Anna Peeters, Bram")
        assertContains(me.get("/suggestions").contentAsString.substringAfter("Asked for"), "Anna, Bram")
        assertContains(me.get("/suggestions?players=${anna.id}&guests=0").contentAsString, "Anna wants to play this")
        assertContains(me.get("/suggestions?players=${anna.id}&players=${bram.id}&guests=0").contentAsString, "Anna and Bram want to play this")

        val cato = browserOf(friend("Cato")).get("/games/$root").contentAsString
        listOf("Anna", "Bram", "Want to play it").forEach { assertFalse(it in cato, it) }
    }

    @Test
    fun `only games on the shelf can be asked for`() {
        val everdell = game("Everdell")
        val anna = browserOf(friend("Anna"))
        assertEquals(404, anna.post("/games/${expansion(everdell, "Pearlbrook")}/interest").status)
        anna.post("/games/$everdell/interest")
        games.setStatus(everdell, Status.SOLD, withExpansions = false)
        assertEquals(404, anna.post("/games/$everdell/interest").status)
        assertFalse("Everdell" in anna.get("/statistics").contentAsString || "Everdell" in ownerBrowser().get("/suggestions").contentAsString)
    }
}
