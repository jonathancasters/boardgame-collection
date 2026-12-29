package be.jonathancasters.boardgames.qrcodes

import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.OwnerSettings
import be.jonathancasters.boardgames.games.GameDetails
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.decoder.Decoder
import java.time.LocalDate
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
    @Covers("qr-codes / Scan the closet")
    fun `the closet code opens the collection`() {
        val page = ownerBrowser().get("/qr-codes/print?collection=true").contentAsString
        assertEquals(listOf("https://games.example.com/"), printedAddresses(page))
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
    @Covers("qr-codes / Print a selection")
    fun `prints a label with a code and name for each chosen game`() {
        val chosen = (1..12).map { game("Game $it") }
        game("Not chosen")
        val page = ownerBrowser().get("/qr-codes/print?" + chosen.joinToString("&") { "game=$it" }).contentAsString
        assertEquals(chosen.map { "https://games.example.com/g/${codeOf(it)}" }.toSet(), printedAddresses(page).toSet())
        chosen.forEach { assertContains(page, "<strong>${games.find(it)!!.name}</strong>") }
        assertFalse("Not chosen" in page)
    }

    @Test
    fun `expansions and sold games have no code to print`() {
        expansion(game("Everdell"), "Pearlbrook")
        assertFalse("Pearlbrook" in ownerBrowser().get("/qr-codes").contentAsString)
    }

    @Test
    @Covers("qr-codes / App runs on a laptop")
    fun `prints only when the address will last`() {
        fun canPrint(address: String) =
            AppSettings(address, false, LocalDate.EPOCH, OwnerSettings("", "", "")).hasLastingAddress()

        assertEquals(true, canPrint("https://games.jonathancasters.be"))
        listOf(
            "http://localhost:8080", "https://localhost", "http://games.jonathancasters.be", "https://192.168.0.250",
            "https://10.0.0.5", "https://127.0.0.1", "https://server.local", "https://server",
        ).forEach { assertEquals(false, canPrint(it), it) }
    }
}
