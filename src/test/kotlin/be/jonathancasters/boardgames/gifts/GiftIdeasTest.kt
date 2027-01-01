package be.jonathancasters.boardgames.gifts

import kotlin.test.Test
import kotlin.test.assertEquals

class GiftIdeasTest {
    @Test
    fun `knows the mechanics of BoardGameGeek by our names`() {
        assertEquals(setOf("Deck building", "Drafting"), ourMechanics(listOf("Deck, Bag, and Pool Building", "Open Drafting", "Income")))
        assertEquals(setOf("Cooperative"), ourMechanics(listOf("Cooperative Game")))
    }
}
