package be.jonathancasters.boardgames.tips

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Browser
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.wishes.Stage
import be.jonathancasters.boardgames.wishes.Wishes
import org.springframework.beans.factory.annotation.Autowired
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class TipsTest : AppTest() {
    @Autowired
    lateinit var tips: Tips

    @Autowired
    lateinit var wishes: Wishes

    private val me by lazy { ownerBrowser() }
    private val friend by lazy { friend("Anna Peeters") }
    private val anna by lazy { browserOf(friend) }

    private fun Browser.tip(name: String, reason: String = "") = post("/tips", "name" to name, "reason" to reason)

    private fun Browser.see(address: String) = get(address).contentAsString

    private fun Browser.answer(tip: Tip, what: String) = post("/tips/${tip.id}/$what")

    @Test
    @Covers("tips / Good idea", "tips / Other friends")
    fun `a tip reaches the owner and nobody else`() {
        assertEquals("/tips?saved", anna.tip("Heat", "You love racing").redirectedUrl)
        assertContains(me.see("/"), "Anna has a tip for you")
        val list = me.see("/wishes")
        listOf("Heat", "You love racing", "Anna Peeters", "Look into it").forEach { assertContains(list, it) }

        val bram = browserOf(friend("Bram"))
        listOf("/", "/tips").forEach { assertFalse("Heat" in bram.see(it), it) }
        bram.tip("Root")
        assertContains(me.see("/"), "You have 2 tips from friends")
    }

    @Test
    @Covers("tips / Look into it", "tips / Say no")
    fun `the owner takes a tip along or says no, and the friend does not see which`() {
        listOf("Heat" to "You love racing", "Root" to "").forEach { (name, reason) -> anna.tip(name, reason) }
        val (root, heat) = tips.open()
        fun mine() = anna.see("/tips").substringAfter("Your tips").substringBefore("</main>").replace(Regex("<input type=\"hidden\"[^>]*>"), "")
        val before = mine()
        repeat(2) { me.answer(heat, "take") }
        me.answer(root, "dismiss")

        val wish = wishes.all().single()
        assertEquals("Heat" to Stage.TO_LOOK_INTO, wish.details.name to wish.details.stage)
        assertContains(me.see("/wishes"), Regex("Tip from Anna</b>\\s*: You love racing"))
        assertFalse("tip for you" in me.see("/"))
        assertContains(before, "Heat")
        assertEquals(before, mine())
    }

    @Test
    @Covers("tips / Take it back")
    fun `a friend takes back only their own tip, and the owner keeps what he took along`() {
        anna.tip("Heat", "You love racing")
        val heat = tips.open().single()
        browserOf(friend("Bram")).answer(heat, "withdraw")
        me.answer(heat, "take")
        assertEquals(1, tips.all().size)
        anna.answer(heat, "withdraw")
        assertEquals(0, tips.all().size)
        assertNull(wishes.all().single().tipId)
        assertFalse("You love racing" in me.see("/wishes"))
    }

    @Test
    @Covers("tips / On the shelf already", "tips / On the want list already")
    fun `says that a game is on the shelf, but not that it is on the want list`() {
        game("Azul")
        val refused = anna.tip("azul", "Lovely")
        assertEquals(422, refused.status)
        listOf("Jonathan has that one already", "value=\"azul\"", ">Lovely</textarea>").forEach { assertContains(refused.contentAsString, it) }

        me.post("/wishes", "name" to "Heat")
        assertEquals(303, anna.tip("https://boardgamegeek.com/boardgame/366013/heat-pedal-metal").status)
        assertEquals(303, anna.tip("HEAT").status)
        val list = me.see("/wishes")
        assertEquals(1, Regex("Already on your list").findAll(list).count())
        assertEquals(1, Regex("Look into it").findAll(list).count())
    }

    @Test
    @Covers("tips / Bought in the meantime")
    fun `a tip for a game that came on the shelf since then can only be put away`() {
        anna.tip("Heat")
        game("Heat")
        val list = me.see("/wishes")
        assertContains(list, "Already on your shelf")
        assertContains(list, "OK, seen")
        assertFalse("Look into it" in list)
    }

    @Test
    fun `tapping twice gives one tip`() {
        repeat(2) { assertEquals("/tips?saved", anna.tip("Heat", "You love racing").redirectedUrl) }
        assertEquals(1, tips.all().size)
        assertContains(anna.tip("Heat", "Another reason").contentAsString, "name=\"to\" value=\"/tips\"")
    }

    @Test
    fun `a wish keeps the name of who gave the tip while it changes, and outlives that friend`() {
        anna.tip("Heat", "You love racing")
        me.answer(tips.open().single(), "take")
        val id = wishes.all().single().id
        me.post("/wishes/$id", "name" to "Heat", "note" to "Nice")
        me.post("/wishes/$id/stage", "stage" to "TO_BUY")
        assertContains(me.see("/wishes"), "Tip from Anna")
        people.forget(friend)
        assertNull(wishes.all().single().tipId)
    }

    @Test
    fun `explains what to correct`() {
        mapOf(" " to "Fill in the name", "a".repeat(151) to "150 characters").forEach { (name, text) -> assertContains(anna.tip(name).contentAsString, text) }
        assertContains(anna.tip("Heat", "a".repeat(301)).contentAsString, "300 characters")
        assertEquals(303, anna.tip("a".repeat(150), "a".repeat(300)).status)
        assertContains(anna.tip("A".repeat(150)).contentAsString, "You already gave that tip")
        (2..10).forEach { assertEquals(303, anna.tip("Game $it").status) }
        assertContains(anna.tip("Game 11").contentAsString, "Ten tips at once is plenty")
        me.answer(tips.open().first(), "dismiss")
        assertEquals(303, anna.tip("Game 11").status)
    }

    @Test
    fun `the owner has no tips to give himself`() {
        assertEquals("/wishes#tips", me.get("/tips").redirectedUrl)
        assertEquals(404, me.tip("Heat").status)
        assertFalse("href=\"/tips\"" in me.see("/"))
        assertContains(anna.see("/"), "href=\"/tips\"")
    }
}
