package be.jonathancasters.boardgames.qrcodes

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.Status
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.decoder.Decoder
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** The public address in the tests is https://games.example.com. */
class QrCodesTest : AppTest() {

    private fun codeOf(game: Long) = games.find(game)!!.code

    private fun printedAddresses(page: String): List<String> =
        Regex(" d=\"([^\"]+)\"").findAll(page).map { scan(it.groupValues[1]) }.toList()

    private fun scan(path: String): String {
        val dark = Regex("M(\\d+) (\\d+)").findAll(path).map { it.groupValues[1].toInt() - 4 to it.groupValues[2].toInt() - 4 }.toList()
        val matrix = BitMatrix(dark.maxOf { it.first } + 1)
        dark.forEach { (x, y) -> matrix.set(x, y) }
        return Decoder().decode(matrix).text
    }

    @Test
    @Covers("qr-codes / Scan as a friend", "qr-codes / Game is renamed")
    fun `a printed code keeps opening its game`() {
        val azul = game("Azul")
        val printed = printedAddresses(ownerBrowser().get("/qr-codes/print?game=$azul").contentAsString).single()
        assertEquals("https://games.example.com/g/${codeOf(azul)}", printed)

        games.change(azul, GameDetails("Azul, first edition", mechanic()))
        val phone = browserOf(friend())
        assertEquals("/games/$azul", phone.get(printed.removePrefix("https://games.example.com")).redirectedUrl)
        assertContains(phone.get("/games/$azul").contentAsString, "name=\"score\"")
    }

    @Test
    @Covers("qr-codes / Unknown visitor", "qr-codes / Friend in another browser")
    fun `scanning without being signed in asks for the link first`() {
        val azul = game("Azul")
        val visitor = browser()
        val invitePage = visitor.get("/g/${codeOf(azul)}").redirectedUrl!!
        assertFalse("Azul" in visitor.get(invitePage).contentAsString)

        val response = visitor.post("/invite", "link" to tokenOf(friend()), "to" to "/g/${codeOf(azul)}")
        assertEquals("/games/$azul", visitor.get(response.redirectedUrl!!).redirectedUrl)
    }

    @Test
    @Covers("qr-codes / Print a selection", "qr-codes / Scan the closet")
    fun `prints a label with a code and name for each chosen game, and one for the closet`() {
        val chosen = (1..12).map { game("Game $it") }
        game("Not chosen")
        val page = ownerBrowser().get("/qr-codes/print?collection=true&" + chosen.joinToString("&") { "game=$it" }).contentAsString
        assertEquals((listOf("/") + chosen.map { "/g/${codeOf(it)}" }).map { "https://games.example.com$it" }.toSet(), printedAddresses(page).toSet())
        chosen.forEach { assertContains(page, "<strong>${games.find(it)!!.name}</strong>") }
        assertFalse("Not chosen" in page)
    }

    @Test
    @Covers("access-control / Friend next to the owner", "access-control / Code of a replaced link")
    fun `a friend scans their invite from the phone of the owner`() {
        val (owner, anna) = ownerBrowser() to friend("Anna")
        fun code() = printedAddresses(owner.get("/people/${anna.id}").contentAsString).single().removePrefix("https://games.example.com")
        val first = code()
        val phone = browser()
        assertContains(phone.get(first).contentAsString, "Continue as Anna")
        phone.post(first)
        assertContains(phone.get("/").contentAsString, "Menu of Anna")

        owner.post("/people/${anna.id}/invite")
        assertEquals(404, browser().get(first).status)
        assertContains(browser().get(code()).contentAsString, "Continue as Anna")

        owner.post("/people/${anna.id}/invite/remove")
        assertFalse("code-dialog" in owner.get("/people/${anna.id}").contentAsString)
    }

    @Test
    fun `asks to choose something only when nothing was chosen`() {
        game("Azul")
        val me = ownerBrowser()
        assertFalse("role=\"alert\"" in me.get("/qr-codes").contentAsString)
        assertContains(me.get(me.get("/qr-codes/print").redirectedUrl!!).contentAsString, "role=\"alert\"")
    }

    @Test
    fun `expansions and sold games have no code to print`() {
        expansion(game("Everdell"), "Pearlbrook")
        games.setStatus(game("Root"), Status.SOLD, withExpansions = false)
        val page = ownerBrowser().get("/qr-codes").contentAsString
        assertContains(page, "Everdell")
        listOf("Pearlbrook", "Root").forEach { assertFalse(it in page, it) }
    }
}
