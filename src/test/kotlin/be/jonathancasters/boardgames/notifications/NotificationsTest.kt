package be.jonathancasters.boardgames.notifications

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Browser
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.FakePhone
import be.jonathancasters.boardgames.FakePushService
import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.Status
import be.jonathancasters.boardgames.language.Language
import be.jonathancasters.boardgames.nights.GameNights
import be.jonathancasters.boardgames.people.Friend
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.Locale
import java.util.concurrent.CountDownLatch
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Today is Sunday 10 January 2027, 20:00. */
class NotificationsTest : AppTest() {
    @Autowired lateinit var devices: NotifiedDevices
    @Autowired lateinit var notifier: Notifier
    @Autowired lateinit var errands: Errands
    @Autowired lateinit var messages: Messages
    @Autowired lateinit var nights: GameNights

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
        val moved = listOf("Game night moved: It’s now Saturday 16 January, not Friday 15 January. Are you coming?\nStaden")
        assertEquals(moved to moved, annasPhone.hears() to bramsPhone.hears())

        me.post("$address/edit", *night(bram, date = "2027-01-17", time = "", place = ""))
        assertEquals(emptyList<String>() to 1, annasPhone.hears() to bramsPhone.hears().size)
        me.post("$address/edit", *night(anna, bram, date = "2027-01-16", time = ""))
        assertContains(annasPhone.hears().single(), "Jonathan invites you")
        assertContains(bramsPhone.hears().single(), "Game night moved")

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
    @Covers("notifications / Anna says yes", "notifications / Wrong button")
    fun `the owner hears an answer once`() {
        val myPhone = FakePhone("owner")
        me.post("/notifications", *myPhone.subscription)
        val address = plan(anna)
        repeat(2) { atAnnas.post("$address/answer", "answer" to "YES") }
        assertEquals(listOf("Anna is coming: Game night on Friday 15 January"), myPhone.hears())
        atAnnas.post("$address/answer", "answer" to "MAYBE")
        assertEquals(listOf("Anna may be coming: Game night on Friday 15 January"), myPhone.hears())
        atAnnas.post("$address/answer", "answer" to "NO")
        assertEquals(listOf("Anna can’t come: Game night on Friday 15 January"), myPhone.hears())

        whileBusy { listOf("YES", "NO", "MAYBE", "YES").forEach { atAnnas.post("$address/answer", "answer" to it) } }
        assertEquals(listOf("Anna is coming: Game night on Friday 15 January"), myPhone.hears())
        whileBusy {
            atAnnas.post("$address/answer", "answer" to "NO")
            nights.cancel(nights.all().single().id)
        }
        assertEquals(emptyList(), myPhone.hears())
    }

    /** What waits for its turn, like when the app gives somebody time to change their mind. */
    private fun whileBusy(action: () -> Unit) {
        val isDone = CountDownLatch(1)
        errands.run { isDone.await() }
        action()
        isDone.countDown()
    }

    @Test
    @Covers("notifications / Three new games", "notifications / Saw it already", "notifications / No new games")
    fun `new games come together, at the end of the day`() {
        atBrams.post("/notifications/topics", "topics" to "NIGHTS")
        fun after(minutes: Long, action: () -> Unit) { clock.forward(Duration.ofMinutes(minutes)); action() }
        fun news() { notifier.tellNewGames(); waitForNews() }

        var azul = 0L
        after(20) { azul = game("Azul") }
        expansion(azul, "Crystal Mosaic")
        after(60) { news() }
        assertEquals("/games/$azul", annasPhone.messages.single()["address"])
        assertEquals(listOf("New on the shelf: Azul: Want to play it? Let me know.") to emptyList(), annasPhone.hears() to bramsPhone.hears())
        news()
        assertEquals(emptyList(), annasPhone.hears())

        after(10) { atAnnas.get("/") }
        after(10) { game("Root") }
        after(10) { atAnnas.get("/") }
        after(10) { listOf("Heat", "Coup", "Catan").forEach { game(it) } }
        games.setStatus(game("Hive"), Status.SOLD, withExpansions = false)
        after(3 * 24 * 60) { news() }
        assertEquals("/", annasPhone.messages.single()["address"])
        val news = annasPhone.hears().single()
        assertContains(news, "3 new games on the shelf: ")
        listOf("Heat", "Coup", "Catan").forEach { assertContains(news, it) }

        after(10) { listOf("A", "B", "C", "D", "E", "F").forEach { game(it) } }
        news()
        assertTrue(annasPhone.hears().single().startsWith("6 new games on the shelf: "))
        after(1) { game("Chess") }
        after(1) { news() }
        assertContains(annasPhone.hears().single(), "Chess")
    }

    @Test
    fun `names at most five new games`() {
        val games = ('A'..'F').mapIndexed { number, name -> Game(number.toLong(), "", null, Status.OWNED, GameDetails("$name")) }
        assertEquals(listOf("A, B, C, D, E", "A, B, C, D, E…"), listOf(games.dropLast(1), games).map { messages.added(it, Locale.ENGLISH).text })
    }

    @Test
    fun `only new games means no game nights`() {
        atAnnas.post("/notifications/topics", "topics" to "NEW_GAMES")
        plan(anna)
        assertEquals(emptyList(), annasPhone.hears())
    }

    @Test
    @Covers("notifications / Only on her phone", "notifications / Does it work", "notifications / Signed out")
    fun `only the device that asked for it, until it signs out`() {
        val laptop = browserOf(anna)
        assertFalse("/notifications/test" in laptop.get("/notifications").contentAsString)
        assertContains(atAnnas.get("/notifications").contentAsString, "/notifications/test")
        whileBusy { repeat(3) { atAnnas.post("/notifications/test") } }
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
    fun `a device that gives trouble does not stop the others`() {
        val (_, key, secret) = annasPhone.subscription
        assertEquals(303, atAnnas.post("/notifications", "address" to "https://${"a".repeat(64)}.push.apple.com/x", key, secret).status)
        plan(anna, bram)
        assertEquals(1, bramsPhone.hears().size)
    }

    @Test
    fun `remembers the last five devices of a person`() {
        val phones = (1..6).map { FakePhone("anna$it") }
        phones.forEach { phone -> clock.forward(Duration.ofMinutes(1)); browserOf(anna).post("/notifications", *phone.subscription) }
        assertEquals((phones.drop(1) + bramsPhone).map { it.address }.toSet(), devices.all().map { it.address.url }.toSet())
    }

    @Test
    fun `never sends to another address than that of a known service`() {
        val (_, key, secret) = annasPhone.subscription
        fun turnOnAt(address: String) = atAnnas.post("/notifications", "address" to address, key, secret).status
        listOf(
            "http://localhost:1/x", "http://192.168.0.1/", "https://push.apple.com.evil.example/x", "https://evil.example/web.push.apple.com", "http://web.push.apple.com/x",
            "https://web.push.apple.com:8443/x", "https://evil.example@web.push.apple.com/x", "https://evil.example#.push.apple.com", "${FakePushService.address}@evil.example/", "file:///etc/passwd", "nothing", "", "https://web.push.apple.com/" + "a".repeat(2000),
        ).forEach { assertEquals(422, turnOnAt(it), it) }
        assertEquals(303, turnOnAt("https://web.push.apple.com/abc"))
        assertEquals(422, atAnnas.post("/notifications", annasPhone.subscription[0], "key" to "abc", secret).status)
    }

    @Test
    @Covers("notifications / Anna may try", "privacy / Before turning them on")
    fun `only for who may try it`() {
        fun Browser.finds() = ("href=\"/notifications\"" in get("/").contentAsString) to (get("/notifications").status == 200)
        devices.letTry(bram, true)
        assertEquals(2, devices.all().size)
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
    fun `keeps its key after a restart`() {
        assertContentEquals(PushSender(db).keys.publicPoint(), PushSender(db).keys.publicPoint())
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
        // Until the end of that Friday in Belgium
        val untilItIsOver = Duration.between(clock.instant(), Instant.parse("2027-01-15T23:00:00Z")).seconds
        assertEquals(listOf("aes128gcm", "high", "$untilItIsOver", "night-${nights.all().single().id}"), listOf("content-encoding", "urgency", "ttl", "topic").map { message.headers[it] })
        val claims = String(Base64.getUrlDecoder().decode(message.headers.getValue("authorization").removePrefix("vapid t=").split(".")[1]))
        assertContains(claims, "\"aud\":\"${FakePushService.address}\"")
        assertFalse("Jonathan" in String(message.body))
    }
}
