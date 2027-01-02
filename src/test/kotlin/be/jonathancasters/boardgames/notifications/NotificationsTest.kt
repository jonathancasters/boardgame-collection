package be.jonathancasters.boardgames.notifications

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Browser
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.FakePhone
import be.jonathancasters.boardgames.FakePushService
import be.jonathancasters.boardgames.games.Status
import be.jonathancasters.boardgames.language.Language
import be.jonathancasters.boardgames.people.Friend
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** Today is Sunday 10 January 2027, 20:00. */
class NotificationsTest : AppTest() {
    @Autowired lateinit var devices: NotifiedDevices
    @Autowired lateinit var notifier: Notifier
    @Autowired lateinit var errands: Errands

    private lateinit var me: Browser
    private lateinit var anna: Friend
    private lateinit var bram: Friend
    private lateinit var annasPhone: FakePhone
    private lateinit var bramsPhone: FakePhone
    private lateinit var atAnnas: Browser
    private lateinit var atBrams: Browser

    @BeforeEach
    fun turnOn() {
        FakePushService.reset()
        me = ownerBrowser()
        anna = friend("Anna Peeters")
        bram = friend("Bram")
        listOf(anna, bram).forEach { devices.letTry(it, true) }
        annasPhone = FakePhone("anna")
        bramsPhone = FakePhone("bram")
        atAnnas = browserOf(anna).apply { post("/notifications", *annasPhone.subscription) }
        atBrams = browserOf(bram).apply { post("/notifications", *bramsPhone.subscription) }
    }

    private fun waitForNews() { errands.run {}.get() }

    /** What arrived since the last time. */
    private fun FakePhone.hears(): List<String> {
        waitForNews()
        return shown.also { FakePushService.arrived.removeIf { message -> address.endsWith(message.path) } }
    }

    private fun night(vararg guests: Friend, date: String = "2027-01-15", time: String = "20:00", place: String = "Staden", note: String = "") =
        arrayOf("date" to date, "time" to time, "place" to place, "note" to note, *guests.map { "guests" to "${it.id}" }.toTypedArray())

    private fun plan(vararg guests: Friend): String = me.post("/nights", *night(*guests)).redirectedUrl!!

    @Test
    @Covers("notifications / Invited", "notifications / Invited later")
    fun `who is invited hears it once`() {
        val address = plan(anna)
        assertEquals("/nights/", address.dropLastWhile { it.isDigit() })
        waitForNews()
        assertEquals(mapOf("title" to "Game night on Friday 15 January", "text" to "Jonathan invites you. Are you coming?\n20:00 · Staden", "subject" to "night-${address.substringAfterLast('/')}", "address" to address), annasPhone.messages.single())
        assertEquals(1 to 0, annasPhone.hears().size to bramsPhone.hears().size)

        plan(anna) // A double tap
        me.post("$address/edit", *night(anna, bram))
        assertEquals(listOf("Game night on Friday 15 January: Jonathan invites you. Are you coming?\n20:00 · Staden"), bramsPhone.hears())
        assertEquals(emptyList(), annasPhone.hears())
    }

    @Test
    @Covers("notifications / Another day for everyone", "notifications / An hour earlier", "notifications / It is off")
    fun `a change reaches who it matters to`() {
        val address = plan(anna, bram)
        atBrams.post("$address/answer", "answer" to "NO")
        listOf(annasPhone, bramsPhone).forEach { it.hears() }

        me.post("$address/edit", *night(anna, bram, time = "19:00", place = ""))
        assertEquals(listOf("Game night on Friday 15 January: The time or the place has changed.\n19:00"), annasPhone.hears())
        me.post("$address/edit", *night(anna, bram, time = "19:00", place = "", note = "Bring chips"))
        assertEquals(emptyList(), annasPhone.hears() + bramsPhone.hears())

        me.post("$address/edit", *night(anna, bram, date = "2027-01-16", time = ""))
        val moved = listOf("Game night moved to Saturday 16 January: It was Friday 15 January. Are you coming?\nStaden")
        assertEquals(moved to moved, annasPhone.hears() to bramsPhone.hears())

        atBrams.post("$address/answer", "answer" to "NO")
        me.post("$address/delete")
        assertEquals(listOf("No game night on Saturday 16 January: Jonathan cancelled it.") to emptyList(), annasPhone.hears() to bramsPhone.hears())
    }

    @Test
    fun `an evening that is over is no news`() {
        val address = plan(anna)
        clock.forward(Duration.ofDays(6))
        annasPhone.hears()
        me.post("$address/edit", *night(anna, bram, time = "19:00"))
        me.post("$address/delete")
        assertEquals(emptyList(), annasPhone.hears() + bramsPhone.hears())
    }

    @Test
    @Covers("notifications / Anna says yes")
    fun `the owner hears an answer once`() {
        val myPhone = FakePhone("owner")
        me.post("/notifications", *myPhone.subscription)
        val address = plan(anna)
        repeat(2) { atAnnas.post("$address/answer", "answer" to "YES") }
        assertEquals(listOf("Anna is coming: Game night on Friday 15 January"), myPhone.hears())
        atAnnas.post("$address/answer", "answer" to "MAYBE")
        atAnnas.post("$address/answer", "answer" to "NO")
        assertEquals(listOf("Anna may be coming: Game night on Friday 15 January", "Anna can’t come: Game night on Friday 15 January"), myPhone.hears())
    }

    @Test
    @Covers("notifications / Three new games", "notifications / Saw it already", "notifications / No new games")
    fun `new games come together, at the end of the day`() {
        atBrams.post("/notifications/topics", "topics" to "NIGHTS")
        clock.forward(Duration.ofHours(1))
        val azul = game("Azul")
        expansion(azul, "Crystal Mosaic")
        notifier.tellNewGames() // For yesterday and today until 18:00
        assertEquals(emptyList(), annasPhone.hears())
        clock.forward(Duration.ofHours(22))
        notifier.tellNewGames()
        waitForNews()
        assertEquals("/games/$azul", annasPhone.messages.single()["address"])
        assertEquals(listOf("New on the shelf: Azul: Want to play it? Let me know.") to emptyList(), annasPhone.hears() to bramsPhone.hears())

        clock.forward(Duration.ofHours(1))
        game("Root")
        clock.forward(Duration.ofHours(2))
        atAnnas.get("/")
        clock.forward(Duration.ofMinutes(5))
        listOf("Heat", "Coup", "Catan").forEach { game(it) }
        games.setStatus(game("Hive"), Status.SOLD, withExpansions = false)
        clock.forward(Duration.ofHours(21))
        notifier.tellNewGames()
        waitForNews()
        assertEquals("/", annasPhone.messages.single()["address"])
        val news = annasPhone.hears().single()
        assertContains(news, "3 new games on the shelf: ")
        listOf("Heat", "Coup", "Catan").forEach { assertContains(news, it) }
        assertFalse("Root" in news)
    }

    @Test
    @Covers("notifications / Only on her phone", "notifications / Does it work", "notifications / Signed out")
    fun `only the device that asked for it, until it signs out`() {
        val laptop = browserOf(anna)
        assertFalse("/notifications/test" in laptop.get("/notifications").contentAsString)
        assertContains(atAnnas.get("/notifications").contentAsString, "/notifications/test")
        atAnnas.post("/notifications/test")
        laptop.post("/notifications/test")
        assertEquals(listOf("It works!: This is what a notification looks like.") to emptyList(), annasPhone.hears() to bramsPhone.hears())

        atBrams.post("/notifications/off")
        plan(anna, bram)
        assertEquals(1 to 0, annasPhone.hears().size to bramsPhone.hears().size)

        atAnnas.post("/logout")
        atBrams.post("/notifications", *bramsPhone.subscription)
        invites.removeAccess(bram)
        plan(anna, bram)
        assertEquals(emptyList(), annasPhone.hears() + bramsPhone.hears())
    }

    @Test
    fun `a phone that another friend signs in on belongs to them`() {
        browserOf(bram).post("/notifications", *annasPhone.subscription)
        plan(anna)
        assertEquals(emptyList(), annasPhone.hears())
    }

    @Test
    fun `speaks the language of the friend`() {
        people.rememberLanguage(anna, Language.DUTCH)
        plan(anna)
        assertEquals(listOf("Spelavond op vrijdag 15 januari: Jonathan nodigt je uit. Kom je?\n20:00 · Staden"), annasPhone.hears())
    }

    @Test
    fun `choosing nothing turns it off`() {
        atAnnas.post("/notifications/topics")
        assertEquals(listOf(bram.id), devices.all().map { it.person.id })
    }

    @Test
    fun `forgets a device that is gone, and keeps one that could not be reached`() {
        FakePushService.answer = 500
        plan(anna)
        annasPhone.hears()
        assertEquals(2, devices.all().size)
        FakePushService.answer = 410
        plan(anna, bram)
        annasPhone.hears()
        assertEquals(0, devices.all().size)
    }

    @Test
    fun `never sends to another address than that of a known service`() {
        val (_, key, secret) = annasPhone.subscription
        fun turnOnAt(address: String) = atAnnas.post("/notifications", "address" to address, key, secret).status
        listOf(
            "http://localhost:1/x", "http://192.168.0.1/", "https://push.apple.com.evil.example/x", "https://evil.example/web.push.apple.com", "http://web.push.apple.com/x",
            "https://web.push.apple.com:8443/x", "https://evil.example@web.push.apple.com/x", "https://evil.example#.push.apple.com", "${FakePushService.address}@evil.example/", "file:///etc/passwd", "nothing", "",
        ).forEach { assertEquals(422, turnOnAt(it), it) }
        assertEquals(303, turnOnAt("https://web.push.apple.com/abc"))
        assertEquals(422, atAnnas.post("/notifications", annasPhone.subscription[0], "key" to "abc", secret).status)
    }

    @Test
    @Covers("notifications / Anna may try", "privacy / Before turning them on")
    fun `only for who may try it`() {
        fun Browser.finds() = ("href=\"/notifications\"" in get("/").contentAsString) to (get("/notifications").status == 200)
        devices.letTry(bram, false)
        assertEquals(listOf(true to true, true to true, false to false), listOf(me, atAnnas, atBrams).map { it.finds() })
        assertEquals(404, atBrams.post("/notifications", *bramsPhone.subscription).status)
        plan(anna, bram)
        assertEquals(1 to 0, annasPhone.hears().size to bramsPhone.hears().size)

        val told = "the address that your browser gives"
        assertEquals(listOf(true, false), listOf(atAnnas, atBrams).map { told in it.get("/privacy").contentAsString })

        assertContains(me.get("/people/${bram.id}").contentAsString, "Let Bram try them")
        assertEquals("/people/${bram.id}", me.post("/people/${bram.id}/notifications", "allowed" to "true").redirectedUrl)
        assertEquals(true to true, atBrams.finds())
    }

    @Test
    fun `the worker is never an old one`() {
        val worker = browser().get("/worker.js")
        assertEquals("no-cache" to "text/javascript", worker.getHeader("Cache-Control") to worker.contentType!!.substringBefore(";"))
        assertContains(worker.contentAsString, "showNotification")
    }

    @Test
    fun `messages are signed, and encrypted`() {
        plan(anna)
        waitForNews()
        val message = FakePushService.arrived.single()
        assertEquals(listOf("aes128gcm", "high", "259200"), listOf("content-encoding", "urgency", "ttl").map { message.headers[it] })
        assertContains(message.headers.getValue("authorization"), "vapid t=")
        assertFalse("Jonathan" in String(message.body))
    }
}
