package be.jonathancasters.boardgames.loans

import arrow.core.left
import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.people.Friend
import org.springframework.beans.factory.annotation.Autowired
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** Today is 10 January 2027. */
class LoansTest : AppTest() {
    @Autowired
    lateinit var loans: Loans

    private val today = "2027-01-10"

    @Test
    @Covers("game-lending / To a friend", "game-lending / Back home")
    fun `lends a game to a friend and takes it back`() {
        val azul = game("Azul")
        val bram = friend("Bram")
        val me = ownerBrowser()
        assertContains(me.get("/games/$azul").contentAsString, "Lend it")
        assertEquals("/games/$azul", me.post("/games/$azul/loan", "person" to "${bram.id}", "name" to "", "date" to today).redirectedUrl)
        assertContains(me.get("/games/$azul").contentAsString, "Bram has it, since 10 January 2027")
        assertContains(me.get("/").contentAsString, "Lent out</em>")
        val form = me.get("/games/$azul/loan").contentAsString
        assertContains(form, "value=\"$today\"")
        assertContains(form, Regex("<input[^>]*name=\"person\"[^>]*checked|<input[^>]*checked[^>]*name=\"person\""))

        assertEquals("/games/$azul", me.post("/games/$azul/loan/end").redirectedUrl)
        assertFalse("Bram has it" in me.get("/games/$azul").contentAsString)
        assertContains(me.get("/loans").contentAsString, "Everything is at home")
    }

    @Test
    @Covers("game-lending / To someone who is not in the app", "game-lending / Who has my games", "game-lending / Sold to the borrower")
    fun `lists what is away, the longest first`() {
        val (azul, root) = game("Azul") to game("Root")
        val bram = friend("Bram")
        val me = ownerBrowser()
        me.post("/games/$azul/loan", "person" to "${bram.id}", "date" to today)
        me.post("/games/$root/loan", "person" to "${bram.id}", "name" to " Aunt  Rita ", "date" to "2026-12-24")
        val list = me.get("/loans").contentAsString
        assertContains(list, "Aunt Rita has it, since 24 December 2026")
        assertContains(list, "Bram has it, since 10 January 2027")
        assertEquals(listOf(root, azul), loans.all().map { it.gameId })

        assertEquals("/loans", me.post("/games/$azul/loan/end", "toList" to "true").redirectedUrl)
        me.post("/games/$root/status", "status" to "FOR_SALE")
        assertEquals(listOf(root), loans.all().map { it.gameId })
        me.post("/games/$root/status", "status" to "SOLD")
        assertEquals(emptyList(), loans.all())
    }

    @Test
    @Covers("game-lending / Another friend looks", "game-lending / Reminder for the borrower", "game-lending / Given back")
    fun `friends only see that a game is away`() {
        val azul = game("Azul")
        val bram = friend("Bram")
        loans.start(Loan(azul, KnownBorrower(bram), LocalDate.of(2027, 1, 3)))
        val anna = browserOf(friend("Anna"))
        val seenByAnna = anna.get("/games/$azul").contentAsString
        assertContains(seenByAnna, "This game is lent out at the moment")
        listOf("Bram", "3 January", "/loan").forEach { assertFalse(it in seenByAnna, it) }
        assertContains(anna.get("/").contentAsString, "Lent out</em>")
        listOf("Bram", "Still to give back").forEach { assertFalse(it in anna.get("/").contentAsString, it) }

        val borrower = browserOf(bram)
        assertContains(borrower.get("/games/$azul").contentAsString, "You borrowed this game, on 3 January 2027")
        val shelf = borrower.get("/").contentAsString
        assertContains(shelf, "At your place</em>")
        assertContains(shelf.substringAfter("Still to give back to Jonathan").substringBefore("</section>"), Regex("Azul</a> <span[^>]*>since 3 January 2027"))
        assertContains(borrower.get("/?q=nothing").contentAsString, "Still to give back")
        loans.end(azul)
        assertFalse("Still to give back" in borrower.get("/").contentAsString)
    }

    @Test
    @Covers("game-lending / Nobody chosen", "game-lending / Still to come")
    fun `asks for what is missing or wrong`() {
        val bram = friend("Bram")
        val day = LocalDate.parse(today)
        fun check(person: Long? = bram.id, name: String = "", date: String = today) = LoanForm(person, name, date).toLoan(1, listOf(bram), day)
        assertEquals(LoanProblem.BORROWER_MISSING.left(), check(person = null))
        assertEquals(LoanProblem.BORROWER_MISSING.left(), check(person = owner.id))
        assertEquals(LoanProblem.BORROWER_TOO_LONG.left(), check(name = "x".repeat(51)))
        assertEquals(LoanProblem.DATE_INVALID.left(), check(date = ""))
        assertEquals(LoanProblem.DATE_INVALID.left(), check(date = "0027-01-01"))
        assertEquals(LoanProblem.IN_FUTURE.left(), check(date = "2027-01-11"))
        assertEquals<Any?>(Loan(1, KnownBorrower(bram), day), check(person = null, name = "bram").getOrNull())

        val azul = game("Azul")
        val response = ownerBrowser().post("/games/$azul/loan", "name" to "", "date" to today)
        assertEquals(422, response.status)
        assertContains(response.contentAsString, "Choose who gets the game")
        assertEquals(emptyList(), loans.all())
    }

    @Test
    fun `lends only base games on the shelf, and forgets a deleted game`() {
        val everdell = game("Everdell")
        val pearlbrook = expansion(everdell, "Pearlbrook")
        val me = ownerBrowser()
        assertEquals(404, me.post("/games/$pearlbrook/loan", "name" to "Rita", "date" to today).status)
        val azul = game("Azul")
        me.post("/games/$azul/loan", "name" to "Rita", "date" to today)
        me.post("/games/$azul/loan", "person" to "${friend("Bram").id}", "date" to today)
        assertEquals(listOf("Bram"), loans.all().map { (it.borrower as KnownBorrower).friend.let(Friend::name) })
        me.post("/games/$azul/delete")
        assertEquals(emptyList(), loans.all())
        me.post("/games/$everdell/status", "status" to "SOLD")
        assertEquals(404, me.get("/games/$everdell/loan").status)
    }
}
