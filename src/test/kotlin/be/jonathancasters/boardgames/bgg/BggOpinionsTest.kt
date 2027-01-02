package be.jonathancasters.boardgames.bgg

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.FakeBgg
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.numbersText
import org.springframework.beans.factory.annotation.Autowired
import java.time.Duration
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class BggOpinionsTest : AppTest() {
    @Autowired
    lateinit var opinions: BggOpinions

    @BeforeTest
    fun startBgg() = FakeBgg.reset()

    @Test
    fun `asks for the average of each game once a month, and compares it with what a friend gives`() {
        val anna = browserOf(friend("Anna"))
        (951..953).forEach { id ->
            FakeBgg.game(id, "Game $id")
            anna.post("/games/${game(GameDetails("Game $id", bggId = id))}/rating", "score" to "9")
        }
        game(GameDetails("Unknown there", bggId = 954))
        repeat(2) { opinions.refresh() }
        assertEquals(mapOf(951 to 7.7, 952 to 7.7, 953 to 7.7), opinions.scores())
        assertEquals(1, FakeBgg.asked.size)
        assertContains(anna.get("/statistics").contentAsString, "1.3 points more on average")

        clock.forward(Duration.ofDays(31))
        opinions.refresh()
        assertEquals(2, FakeBgg.asked.size)
    }

    @Test
    @Covers("game-suggestions / Just the two of us", "game-collection / Box says two to four", "game-collection / Three at the table")
    fun `says with how many players a game is best, and remembers it when an answer fails`() {
        FakeBgg.game(961, "Azul", poll = mapOf("1" to listOf(0, 0, 70), "2" to listOf(60, 30, 5), "3" to listOf(40, 30, 5), "4" to listOf(1, 5, 60), "5" to listOf(50, 1, 1)))
        val azul = game(GameDetails("Azul", players = 2..4, bggId = 961))
        opinions.refresh()
        val anna = browserOf(friend("Anna"))
        fun onPage() = assertContains(anna.get("/games/$azul").contentAsString, Regex("Best with</dt><dd>2–3 .*\\s*.*Less fun with</dt><dd>4 "))
        onPage()
        assertContains(anna.get("/?players=3").contentAsString, "Best with 3")
        assertFalse("Best with" in anna.get("/?players=4").contentAsString)
        assertContains(ownerBrowser().get("/suggestions?players=${people.owner().id}&guests=1").contentAsString, "Best with 2, says BoardGameGeek")
        assertContains(ownerBrowser().get("/suggestions?players=${people.owner().id}&guests=3").contentAsString, "Less fun with 4, says BoardGameGeek")

        clock.forward(Duration.ofDays(31))
        FakeBgg.reset()
        opinions.refresh()
        assertEquals(1, FakeBgg.asked.size)
        onPage()
    }

    @Test
    fun `writes numbers the short way`() {
        assertEquals(listOf("2, 4–6", "3", null), listOf(setOf(6, 2, 4, 5), setOf(3), emptySet()).map(::numbersText))
    }
}
