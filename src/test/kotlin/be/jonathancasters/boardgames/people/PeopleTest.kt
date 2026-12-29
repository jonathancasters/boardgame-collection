package be.jonathancasters.boardgames.people

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class PeopleTest : AppTest() {
    private val browser by lazy { ownerBrowser() }

    @Test
    @Covers("access-control / Owner in the people list")
    fun `the owner is a person who cannot be removed`() {
        assertContains(browser.get("/people").contentAsString, "Owner")
        val page = browser.get("/people/${owner.id}").contentAsString
        assertFalse("Remove access" in page)
        assertEquals(400, browser.post("/people/${owner.id}/invite/remove").status)
        assertEquals(400, browser.post("/people/${owner.id}/invite").status)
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
        val page = browserOf(anna).get("/").contentAsString
        assertFalse(tokenOf(anna) in page)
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
        assertContains(browserOf(anna).get("/").contentAsString, "Hi Anna")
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
    fun `a name is shown as text, never as code`() {
        friend("<script>alert(1)</script>")
        assertFalse("<script>alert" in browser.get("/people").contentAsString)
    }

    @Test
    fun `each action says what happened`() {
        fun pageAfter(address: String, vararg fields: Pair<String, String>) =
            browser.get(browser.post(address, *fields).redirectedUrl!!).contentAsString

        assertContains(pageAfter("/people", "name" to "Anna"), "Added.")
        val anna = people.all().single { it.name == "Anna" }
        assertContains(browser.get("/people").contentAsString, "/people/${anna.id}")
        assertContains(pageAfter("/people/${anna.id}/invite"), "The link is ready to send.")
        assertContains(pageAfter("/people/${anna.id}/invite"), "New link made.")
        assertContains(pageAfter("/people/${anna.id}/name", "name" to "Annelies"), "Name saved.")
        assertContains(pageAfter("/people/${anna.id}/invite/remove"), "Access removed.")
        assertEquals(200, browser.get("/people/${anna.id}?done=nonsense").status)
    }

    @Test
    fun `an unknown person gives a clear page`() = assertEquals(404, browser.get("/people/999999").status)
}
