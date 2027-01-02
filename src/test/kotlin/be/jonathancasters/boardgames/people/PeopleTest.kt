package be.jonathancasters.boardgames.people

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.loans.KnownBorrower
import be.jonathancasters.boardgames.loans.Loan
import be.jonathancasters.boardgames.loans.Loans
import be.jonathancasters.boardgames.nights.GameNights
import be.jonathancasters.boardgames.nights.NightDetails
import be.jonathancasters.boardgames.plays.PlayDetails
import be.jonathancasters.boardgames.plays.Plays
import org.springframework.beans.factory.annotation.Autowired
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class PeopleTest : AppTest() {
    @Autowired
    lateinit var plays: Plays

    @Autowired
    lateinit var nights: GameNights

    @Autowired
    lateinit var loans: Loans

    private val browser by lazy { ownerBrowser() }

    @Test
    @Covers("access-control / Owner in the people list")
    fun `the owner is a person who cannot be removed`() {
        assertContains(browser.get("/people").contentAsString, "Owner")
        val page = browser.get("/people/${owner.id}").contentAsString
        assertFalse("Remove access" in page)
        assertEquals(404, browser.post("/people/${owner.id}/invite/remove").status)
        assertEquals(404, browser.post("/people/${owner.id}/invite").status)
        assertEquals(200, browser.get("/people").status)
    }

    @Test
    @Covers("access-control / Friend lost the link")
    fun `a new friend gets a link that the owner can see again later`() {
        val page = browser.post("/people", "name" to " Anna ", "invite" to "true").redirectedUrl!!
        val anna = people.all().single { it.name == "Anna" }
        val link = "https://games.example.com/i/${tokenOf(anna)}"
        assertContains(browser.get(page).contentAsString, link)

        val phone = browserOf(anna)
        val later = browser.get("/people/${anna.id}").contentAsString
        assertContains(later, link)
        assertContains(later, "Last used to sign in on 10 January 2027, 20:00")
        assertEquals(200, phone.get("/").status)
    }

    @Test
    fun `friends never see an invite link`() {
        val anna = friend()
        val phone = browserOf(anna)
        listOf("/", "/people", "/people/${anna.id}").forEach { assertFalse(tokenOf(anna) in phone.get(it).contentAsString, it) }
    }

    @Test
    @Covers("access-control / Replace a shared link")
    fun `replacing a link stops the old link and every device that used it`() {
        val anna = friend()
        val oldToken = tokenOf(anna)
        val phones = listOf(browserOf(anna), browserOf(anna))
        val someoneElse = browserOf(friend("Bram"))

        browser.post("/people/${anna.id}/invite")

        assertNotEquals(oldToken, tokenOf(anna))
        phones.forEach { assertEquals(302, it.get("/").status) }
        assertEquals(404, browser().post("/i/$oldToken").status)
        assertEquals(200, someoneElse.get("/").status)
    }

    @Test
    @Covers("access-control / Give access again")
    fun `someone whose access was removed can return as the same person`() {
        val anna = friend()
        val phone = browserOf(anna)
        browser.post("/people/${anna.id}/invite/remove")
        assertEquals(302, phone.get("/").status)
        assertNull(invites.of(anna.id))

        browser.post("/people/${anna.id}/invite")
        assertContains(browserOf(anna).get("/").contentAsString, "Menu of Anna")
        assertEquals(2, people.all().size)
    }

    @Test
    @Covers("access-control / Player without access")
    fun `a person without a link is listed and cannot sign in`() {
        browser.post("/people", "name" to "Oma")
        assertContains(browser.get("/people").contentAsString, "No invite link")
        assertNull(invites.of(people.all().single { it.name == "Oma" }.id))
    }

    @Test
    @Covers("access-control / Name already used")
    fun `a name can be used only once, and what was typed is kept`() {
        friend("Anna")
        val adding = browser.post("/people", "name" to "anna", "invite" to "true")
        assertEquals(422, adding.status)
        assertContains(adding.contentAsString, "already has that name")
        assertContains(adding.contentAsString, "value=\"anna\"")
        assertContains(adding.contentAsString, "checked=\"checked\"")
        assertFalse(Regex("name=\"invite\"[^>]*checked|checked[^>]*name=\"invite\"") in browser.post("/people", "name" to "anna").contentAsString)

        val bram = friend("Bram")
        assertEquals(422, browser.post("/people/${bram.id}/name", "name" to "Anna").status)
        assertEquals("Bram", people.find(bram.id)!!.name)
    }

    @Test
    fun `an empty or very long name is refused`() {
        assertEquals(422, browser.post("/people", "name" to "  ").status)
        assertEquals(422, browser.post("/people", "name" to "a".repeat(51)).status)
        assertEquals(1, people.all().size)
    }

    @Test
    fun `the owner can change a name`() {
        val anna = friend()
        browser.post("/people/${anna.id}/name", "name" to "Annelies")
        assertEquals("Annelies", people.find(anna.id)!!.name)
    }

    @Test
    fun `names that look the same are the same`() {
        friend("Zo\u00eb")
        assertEquals(422, browser.post("/people", "name" to "Zoe\u0308 \u200b").status)
    }

    @Test
    fun `an unknown person gives a clear page`() = assertEquals(404, browser.get("/people/999999").status)

    @Test
    @Covers("access-control / Gone completely")
    fun `removing a friend completely takes everything they said along, and leaves the others alone`() {
        val (anna, bram) = friend("Anna") to friend("Bram")
        val azul = game()
        val play = plays.add(azul, PlayDetails(LocalDate.of(2027, 1, 2), playerIds = setOf(anna.id, bram.id), minutes = 60))
        val night = nights.plan(NightDetails(LocalDate.of(2027, 1, 15), null, null, null, setOf(anna.id, bram.id)))
        nights.propose(nights.find(night)!!, azul)
        val phones = listOf(anna, bram).map(::browserOf)
        val gifts = listOf("Heat", "Root").map { name -> browser.post("/wishes", "name" to name); db.sql("select max(id) from wishes").query(Long::class.java).single() }
        phones.forEachIndexed { number, it ->
            it.post("/games/$azul/rating", "score" to "3", "comment" to "Too dry")
            it.post("/games/$azul/interest")
            it.post("/nights/$night/answer", "answer" to "YES")
            it.post("/nights/$night/games/$azul/vote", "up" to "true")
            it.post("/nights/$night/brought", "name" to "Mine $number")
            it.post("/tips", "name" to "Heat")
            it.post("/gifts/wishes/${gifts[number]}")
        }

        assertEquals("/people?done=FORGOTTEN", browser.post("/people/${anna.id}/forget").redirectedUrl)

        assertEquals(listOf(302, 200), phones.map { it.get("/").status })
        assertNull(people.find(anna.id))
        assertEquals(listOf("Mine 1"), db.sql("select name from games where name like 'Mine%'").query(String::class.java).list())
        assertEquals(setOf(bram.id) to null, plays.find(play)!!.details.let { it.playerIds to it.minutes })
        // Also finds the tables that somebody adds later
        val tables = db.sql("select conrelid::regclass::text, attname from pg_constraint join pg_attribute on attrelid = conrelid and attnum = conkey[1] where confrelid = 'people'::regclass")
            .query { row, _ -> row.getString(1) to row.getString(2) }.list().toMap()
        assertEquals(12, tables.size, "Does a friend leave all of $tables?")
        (tables - "loans").forEach { (table, column) ->
            assertEquals(1, db.sql("select count(*) from $table where $column = :id").param("id", bram.id).query(Int::class.java).single(), table)
        }
    }

    @Test
    @Covers("access-control / Played without the owner")
    fun `a play without the owner does not become one of his when its players are removed`() {
        val (anna, bram) = friend("Anna") to friend("Bram")
        val root = game("Root")
        val withoutMe = plays.add(root, PlayDetails(LocalDate.of(2027, 1, 2), playerIds = setOf(anna.id, bram.id)))
        val withMe = plays.add(root, PlayDetails(LocalDate.of(2027, 1, 3), playerIds = setOf(anna.id, owner.id)))
        listOf(anna, bram).forEach { browser.post("/people/${it.id}/forget") }
        assertEquals(listOf(false, true), listOf(withoutMe, withMe).map { plays.find(it)!!.includes(owner) })

        // Until the owner says who played after all
        plays.change(plays.find(withoutMe)!!, PlayDetails(LocalDate.of(2027, 1, 2), playerIds = setOf(owner.id)))
        plays.change(plays.find(withoutMe)!!, PlayDetails(LocalDate.of(2027, 1, 2)))
        assertEquals(true, plays.find(withoutMe)!!.includes(owner))
    }

    @Test
    @Covers("access-control / Still has a game")
    fun `somebody who still has a game stays until it is back`() {
        val anna = friend("Anna")
        val azul = game()
        loans.start(Loan(azul, KnownBorrower(anna), LocalDate.of(2027, 1, 2)))
        val play = plays.add(azul, PlayDetails(LocalDate.of(2027, 1, 2), playerIds = setOf(anna.id)))
        val refused = browser.post("/people/${anna.id}/forget")
        assertEquals(422, refused.status)
        assertContains(refused.contentAsString, "Anna still has a game of yours")
        assertEquals(false, plays.find(play)!!.wasWithoutOwner)
        loans.end(azul)
        assertEquals(303, browser.post("/people/${anna.id}/forget").status)
        assertEquals(404, browser.post("/people/${owner.id}/forget").status)
    }
}
