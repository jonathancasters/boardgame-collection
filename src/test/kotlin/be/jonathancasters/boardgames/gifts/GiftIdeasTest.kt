package be.jonathancasters.boardgames.gifts

import kotlin.test.Test
import kotlin.test.assertEquals

class GiftIdeasTest {
    @Test
    fun `knows the mechanics of BoardGameGeek by our codes`() {
        assertEquals(setOf("DECK_BUILDING", "DRAFTING"), ourMechanics(listOf("Deck, Bag, and Pool Building", "Open Drafting", "Income")))
        assertEquals(setOf("AUCTIONS"), ourMechanics(listOf("Auction: English")))
        assertEquals(emptySet(), ourMechanics(listOf("Semi-Cooperative Game", "Action Drafting")), "only looks like one of ours")
    }
}
