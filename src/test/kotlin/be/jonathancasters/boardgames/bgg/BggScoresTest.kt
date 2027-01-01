package be.jonathancasters.boardgames.bgg

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.FakeBgg
import be.jonathancasters.boardgames.games.GameDetails
import org.springframework.beans.factory.annotation.Autowired
import java.time.Duration
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class BggScoresTest : AppTest() {
    @Autowired
    lateinit var scores: BggScores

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
        repeat(2) { scores.refresh() }
        assertEquals(mapOf(951 to 7.7, 952 to 7.7, 953 to 7.7), scores.all())
        assertEquals(1, FakeBgg.asked.size)
        assertContains(anna.get("/statistics").contentAsString, "1.3 points more on average")

        clock.forward(Duration.ofDays(31))
        scores.refresh()
        assertEquals(2, FakeBgg.asked.size)
    }
}
