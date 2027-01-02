package be.jonathancasters.boardgames.nights

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Browser
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.OtherGames
import be.jonathancasters.boardgames.games.Status
import be.jonathancasters.boardgames.interest.Interests
import be.jonathancasters.boardgames.loans.KnownBorrower
import be.jonathancasters.boardgames.loans.Loan
import be.jonathancasters.boardgames.loans.Loans
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.plays.PlayDetails
import be.jonathancasters.boardgames.plays.Plays
import be.jonathancasters.boardgames.ratings.Opinion
import be.jonathancasters.boardgames.ratings.Ratings
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import java.time.Duration
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Today is Sunday 10 January 2027, and the game night is on Friday the 15th. */
class GameNightsTest : AppTest() {
    @Autowired
    lateinit var nights: GameNights

    @Autowired
    lateinit var otherGames: OtherGames

    @Autowired
    lateinit var plays: Plays

    @Autowired
    lateinit var loans: Loans

    @Autowired
    lateinit var interests: Interests

    @Autowired
    lateinit var ratings: Ratings

    private lateinit var me: Browser
    private lateinit var anna: Friend
    private lateinit var bram: Friend

    @BeforeEach
    fun invitePeople() {
        me = ownerBrowser()
        anna = friend("Anna Peeters")
        bram = friend("Bram")
    }

    private val night get() = nights.all().single()

    private fun plan(vararg guests: Friend = arrayOf(anna, bram), date: String = "2027-01-15"): String =
        me.post("/nights", "date" to date, "time" to "20:00", "place" to "Bij mij", "note" to "Breng chips mee", *guests.map { "guests" to "${it.id}" }.toTypedArray()).redirectedUrl!!

    private fun Browser.see(address: String) = get(address).contentAsString

    private fun Browser.answer(address: String, answer: String) = post("$address/answer", "answer" to answer)

    private fun Browser.vote(address: String, game: Long, up: Boolean = true) = post("$address/games/$game/vote", "up" to "$up")

    private fun namesOn(page: String) = Regex("<strong>([^<]*)").findAll(page).map { it.groupValues[1] }.toList()

    private fun textOf(page: String) = page.replace(Regex("<[^>]*>"), "").replace(Regex("\\s+"), " ")

    private fun offered(address: String) = Regex("name=\"game\"[^>]*value=\"(\\d+)\"").findAll(me.see(address).substringBefore("<select")).map { it.groupValues[1].toLong() }.toSet()

    @Test
    @Covers("game-nights / Tell the group")
    fun `the message to share says when it is, and friends do not get the button`() {
        val page = plan()
        assertContains(me.see(page), "data-share=\"Game night on Friday 15 January, from 20:00! Are you coming? Let me know here:\"")
        assertContains(me.see(page), Regex("<input id=\"link\"[^>]*value=\"https://games.example.com$page\""))
        nights.propose(night, game())
        assertContains(me.see(page), "Let me know here, and vote for a game:\"")
        assertFalse("data-share" in browserOf(anna).see(page))
    }

    @Test
    @Covers("game-nights / Friday at my place", "game-nights / Not invited", "game-nights / Cancelled")
    fun `only who is invited sees the evening`() {
        val address = plan()
        val cato = browserOf(friend("Cato"))
        listOf(me, browserOf(anna), browserOf(bram)).forEach {
            assertContains(it.see("/"), "Game night on Friday 15 January")
            assertContains(it.see("/nights"), "Friday 15 January")
            assertContains(it.see("/statistics").substringBefore("</header>"), "href=\"/nights\"")
            val page = it.see(address)
            listOf("From</span> 20:00", "Bij mij", "Breng chips mee", "Anna Peeters", "Bram").forEach { text -> assertContains(page, text) }
        }
        assertFalse("Game night on" in cato.see("/") || "15 January" in cato.see("/nights"))
        assertEquals(listOf(404, 404, 404), listOf(cato.get(address), cato.answer(address, "YES"), cato.vote(address, game("Azul"))).map { it.status })
        assertFalse("Put on the list" in browserOf(anna).see(address) || "/edit" in browserOf(anna).see(address))
        assertContains(me.see(address), "https://games.example.com$address")

        assertEquals("/nights", me.post("$address/delete").redirectedUrl)
        assertEquals(404, browserOf(anna).get(address).status)
        assertFalse("Game night on" in me.see("/"))
    }

    @Test
    @Covers("game-nights / Friday in one look", "game-nights / Nothing chosen yet")
    fun `the overview says who comes, where, and how many games`() {
        val cato = friend("Cato")
        val address = plan(anna, bram, cato)
        val (azul, root, heat) = listOf(game("Azul"), game("Root"), game("Heat"))
        listOf(azul, root, heat).forEach { nights.propose(night, it) }
        browserOf(bram).answer(address, "YES")
        fun faces(who: Browser) = Regex("title=\"([^\"]*)").findAll(who.see("/nights").substringAfter("class=\"faces\"")).map { it.groupValues[1] }.toList()
        fun overview(who: Browser) = textOf(who.see("/nights").substringAfter("class=\"list nights\"").substringBefore("</main>"))
        listOf("20:00", "Bij mij", "3 games on the list").forEach { assertContains(overview(me), it) }
        assertEquals(listOf("Jonathan", "Bram: Yes", "Anna Peeters: No answer yet", "Cato: No answer yet"), faces(me))

        browserOf(anna).answer(address, "MAYBE")
        browserOf(cato).answer(address, "NO")
        browserOf(bram).bring(address, "Catan")
        listOf(azul, root, broughtGame("Catan")).forEach { nights.choose(night, it, true) }
        assertEquals(listOf("Jonathan", "Bram: Yes", "Anna Peeters: Maybe"), faces(browserOf(anna)))
        assertContains(overview(browserOf(anna)), "3 games chosen")
        assertContains(overview(browserOf(anna)), "You may be coming")

        games.setStatus(azul, Status.SOLD, withExpansions = false)
        browserOf(bram).answer(address, "NO")
        assertContains(overview(me), "1 game chosen")
    }

    @Test
    @Covers("game-nights / Forgot something")
    fun `says what is wrong and keeps the rest`() {
        val response = me.post("/nights", "date" to "2027-01-09", "place" to "Bij mij", "guests" to "${anna.id}")
        assertEquals(422, response.status)
        assertContains(response.contentAsString, "That day is over")
        assertContains(response.contentAsString, "value=\"Bij mij\"")
        assertContains(me.post("/nights", "date" to "2027-01-15").contentAsString, "Choose who you invite")
        assertEquals(emptyList(), nights.all())
    }

    @Test
    @Covers("game-nights / Anna comes", "game-nights / Another day")
    fun `friends answer, and answer again for another day`() {
        val address = plan()
        val annasPhone = browserOf(anna)
        assertContains(annasPhone.see("/"), "Are you coming?")
        assertEquals("$address?answered", annasPhone.answer(address, "YES").redirectedUrl)
        assertFalse("Saved." in annasPhone.see(address))
        assertContains(annasPhone.see("$address?answered"), "Saved.")
        assertContains(annasPhone.see("/"), "You are coming")
        listOf(me, browserOf(bram)).forEach { assertContains(it.see(address), "answer-YES") }
        assertContains(me.see("/"), "1 of 2 answered")

        val games = game("Azul")
        nights.propose(night, games)
        nights.answer(night, bram, Answer.MAYBE)
        listOf(bram, owner).forEach { nights.vote(night, it, games, up = true) }
        me.post("$address/edit", "date" to "2027-01-15", "time" to "19:00", "guests" to "${anna.id}")
        assertEquals(mapOf("Anna Peeters" to Answer.YES), night.guests.associate { it.friend.name to it.answer })
        assertEquals(mapOf(games to setOf(owner.id)), night.votes)

        me.post("$address/edit", "date" to "2027-01-16", "guests" to "${anna.id}", "guests" to "${bram.id}")
        assertEquals(mapOf<String, Answer?>("Anna Peeters" to null, "Bram" to null), night.guests.associate { it.friend.name to it.answer })
        assertContains(annasPhone.see("/"), "Are you coming?")
    }

    @Test
    @Covers("game-nights / Two votes for Root", "game-nights / Not coming after all")
    fun `counts the votes of who comes`() {
        val address = plan()
        val (azul, root) = game("Azul") to game("Root")
        listOf(azul, root).forEach { assertEquals("$address#games", me.post("$address/games", "game" to "$it").redirectedUrl) }
        val (annasPhone, bramsPhone) = browserOf(anna) to browserOf(bram)
        annasPhone.vote(address, azul)
        listOf(annasPhone, bramsPhone).forEach { it.vote(address, root) }
        bramsPhone.vote(address, 999)

        val seenByBram = bramsPhone.see(address)
        assertEquals(listOf("Root", "Azul"), namesOn(seenByBram))
        assertContains(seenByBram, "2 votes")
        assertContains(seenByBram, "1 vote<")
        assertFalse("Anna, Bram" in seenByBram)
        assertContains(me.see(address), "Anna, Bram")
        assertEquals(listOf("true", "false"), Regex("<button[^>]*class=\"toggle vote\"[^>]*>").findAll(seenByBram).map { it.value.substringAfter("aria-pressed=\"").substringBefore('"') }.toList())

        annasPhone.answer(address, "NO")
        assertEquals(setOf(bram.id) to emptySet(), night.votesFor(root) to night.votesFor(azul))
        assertFalse("toggle vote" in annasPhone.see(address))
        annasPhone.answer(address, "YES")
        assertEquals(setOf(anna.id), night.votesFor(azul))
        annasPhone.vote(address, root, up = false)
        me.vote(address, azul)
        assertEquals(mapOf(azul to setOf(anna.id, owner.id), root to setOf(bram.id)), night.votes)
        me.post("$address/games/$azul/remove")
        assertEquals(mapOf(root to setOf(bram.id)), night.votes)
        assertEquals(404, me.answer(address, "YES").status)
    }

    @Test
    @Covers("game-nights / As many votes", "game-nights / New on the list")
    fun `ranks by votes, then by rating, and shows what is new`() {
        val address = plan()
        val (azul, root, hive, coup) = listOf("Azul", "Root", "Hive", "Coup").map { name -> game(name).also { nights.propose(night, it); clock.forward(Duration.ofMinutes(1)) } }
        val annasPhone = browserOf(anna)
        assertEquals(listOf("Coup", "Hive", "Root", "Azul"), namesOn(annasPhone.see(address)))
        ratings.rate(azul, bram, Opinion(9, null))
        ratings.rate(root, bram, Opinion(6, null))
        assertEquals(listOf("Coup", "Hive", "Root", "Azul"), namesOn(annasPhone.see(address)))
        listOf(azul, root, hive).forEach { annasPhone.vote(address, it) }
        assertEquals(listOf("Azul", "Root", "Hive", "Coup"), namesOn(annasPhone.see(address)))
        browserOf(bram).vote(address, coup)
        browserOf(bram).vote(address, hive)
        assertEquals(listOf("Hive", "Azul", "Root", "Coup"), namesOn(annasPhone.see(address)))
    }

    @Test
    @Covers("game-nights / Four people come", "game-nights / Rested by then", "game-nights / Sold in the meantime")
    fun `offers what suits who comes on that day`() {
        val cato = friend("Cato")
        val address = plan(anna, bram, cato, date = "2027-03-20")
        val three = game(GameDetails("Three", players = 2..3))
        val four = game(GameDetails("Four", players = 4..4))
        plays.add(four, PlayDetails(LocalDate.of(2027, 1, 10), playerIds = setOf(owner.id, anna.id, bram.id, cato.id)))
        assertEquals(setOf(four), offered(address))
        browserOf(cato).answer(address, "NO")
        assertEquals(setOf(three), offered(address))

        me.post("$address/games", "game" to "$three")
        assertEquals(emptySet(), offered(address))
        assertContains(me.see(address), "<strong>Three")
        assertEquals(404, me.post("$address/games", "game" to "${expansion(three, "More")}").status)
        games.setStatus(three, Status.SOLD, withExpansions = false)
        assertFalse("Three" in browserOf(anna).see(address))
    }

    @Test
    fun `shows what is already filled in, and who cannot answer`() {
        val address = plan()
        val annasPhone = browserOf(anna)
        annasPhone.answer(address, "MAYBE")
        fun chosenIn(page: String, name: String) = Regex("<input[^>]*name=\"$name\"[^>]*>").findAll(page).map { it.value }.filter { "checked" in it }.map { it.substringAfter("value=\"").substringBefore('"') }.toSet()
        assertContains(annasPhone.see(address), Regex("<button[^>]*aria-pressed=\"true\"[^>]*>Maybe"))

        val form = me.see("$address/edit")
        listOf("2027-01-15", "20:00", "Bij mij").forEach { assertContains(form, "value=\"$it\"") }
        assertContains(form, "Breng chips mee</textarea>")
        assertEquals(setOf("${anna.id}", "${bram.id}"), chosenIn(form, "guests"))
        assertEquals(address, me.post("$address/edit", "date" to "2027-01-15", "guests" to "${bram.id}").redirectedUrl)

        assertFalse("Has no invite link yet" in me.see(address))
        invites.removeAccess(bram)
        assertContains(me.see(address), "Has no invite link yet")
    }

    @Test
    fun `eight games is the most, without the ones that were sold`() {
        val address = plan()
        val all = (1..10).map { game("Game $it") }
        all.take(9).forEach { me.post("$address/games", "game" to "$it") }
        assertEquals(all.take(8).toSet(), night.votes.keys)
        assertContains(me.see(address), "The list is full")
        games.setStatus(all[0], Status.SOLD, withExpansions = false)
        assertFalse("The list is full" in me.see(address))
        me.post("$address/games", "game" to "${all[9]}")
        assertContains(me.see(address), "<strong>Game 10")
        assertContains(me.see(address), "The list is full")
    }

    @Test
    fun `offers more when the first ideas are on the list, and what somebody asked for`() {
        val address = plan()
        val all = (1..9).map { game(GameDetails("Game $it", players = 3..3)) }
        loans.start(Loan(all[0], KnownBorrower(friend("Cato")), LocalDate.of(2027, 1, 3)))
        loans.start(Loan(all[1], KnownBorrower(bram), LocalDate.of(2027, 1, 3)))
        interests.show(anna, all[8])
        val first = offered(address)
        assertTrue(all[8] in first && all[0] !in first)
        first.forEach { nights.propose(night, it) }
        assertEquals(all.toSet() - first - all[0], offered(address))
        first.forEach { nights.withdraw(night, it) }
        nights.propose(night, all[0])
        nights.propose(night, all[1])
        assertContains(me.see(address), "Cato has it")
        val seenByAnna = browserOf(anna).see(address)
        assertContains(seenByAnna, "Lent out")
        assertFalse("Cato" in seenByAnna)
        assertContains(browserOf(bram).see(address), "At your place")
    }

    @Test
    fun `offers first what is best with this many people`() {
        val address = plan()
        listOf(971 to "{}", 972 to "{3}", 973 to "{}").forEach { (number, best) ->
            game(GameDetails("Game $number", players = 2..4, bggId = number))
            db.sql("insert into bgg_opinions (bgg_id, best_with, asked_at) values ($number, '$best', now())").update()
        }
        assertEquals(games.findByBggId(972)!!.id, Regex("name=\"game\"[^>]*value=\"(\\d+)\"").find(me.see(address))!!.groupValues[1].toLong())
    }

    @Test
    fun `names the expansion that this group needs`() {
        val address = plan()
        val everdell = game(GameDetails("Everdell", players = 1..2))
        val newleaf = games.add(GameDetails("Newleaf", players = 1..6), everdell).getOrNull()!!
        assertContains(me.see(address), "With Newleaf</small>")
        nights.propose(night, everdell)
        assertContains(browserOf(anna).see(address), "With Newleaf")
        clock.forward(Duration.ofDays(5))
        assertContains(me.see(address), "expansions=$newleaf")
        browserOf(anna).answer(address, "NO")
        assertFalse("Newleaf" in me.see(address))
    }

    @Test
    fun `a double tap plans one evening, and a late vote does not stay`() {
        val address = plan()
        assertEquals(address, plan())
        assertEquals(1, nights.all().size)
        clock.forward(Duration.ofSeconds(11))
        assertTrue(plan() != address)
        val before = nights.all().first()
        val azul = game("Azul")
        nights.propose(before, azul)
        nights.change(before, before.details.copy(guestIds = setOf(anna.id)))
        nights.answer(before, bram, Answer.YES)
        nights.vote(before, bram, azul, up = true)
        assertEquals(listOf(anna), nights.find(before.id)!!.guests.map { it.friend })
        assertEquals(mapOf(azul to emptySet()), nights.find(before.id)!!.votes)
    }

    @Test
    @Covers("game-nights / What we really play", "game-nights / Until when")
    fun `counts how long the chosen games take`() {
        val address = plan()
        val azul = game(GameDetails("Azul", playtime = 30..45))
        val root = game(GameDetails("Root", playtime = 60..90))
        val hive = game("Hive")
        listOf(azul, root, hive).forEach { nights.propose(night, it) }
        assertContains(textOf(me.see(address)), "Everything on the list takes about 2h–2h45, so until between 22:00 and 22:45. That includes 15 minutes per game to set up and explain. I don’t know how long this takes: Hive.")
        assertFalse("Takes about" in browserOf(anna).see(address))

        browserOf(anna).vote(address, root)
        assertEquals(address, me.post("$address/games/$azul/choose", "chosen" to "true").redirectedUrl)
        val seenByAnna = browserOf(anna).see(address)
        assertContains(textOf(seenByAnna), "What is chosen takes about 45 min–1h, so until between 20:45 and 21:00.")
        assertContains(textOf(seenByAnna), "Takes about ± 45 min–1h")
        assertContains(seenByAnna.substringAfter("<strong>Azul").substringBefore("<strong>"), "We play this")
        assertFalse("We play this" in seenByAnna.substringAfter("<strong>Root").substringBefore("<strong>"))
        assertEquals(403, browserOf(anna).post("$address/games/$root/choose", "chosen" to "true").status)

        me.post("$address/games/$azul/choose", "chosen" to "false")
        assertContains(textOf(me.see(address)), "Everything on the list")

        me.post("$address/games/$hive/choose", "chosen" to "true")
        assertContains(textOf(browserOf(anna).see(address)), "I don’t know how long this takes: Hive.")
        games.setStatus(hive, Status.SOLD, withExpansions = false)
        assertContains(textOf(me.see(address)), "Everything on the list")
    }

    @Test
    @Covers("game-nights / Too late", "game-nights / On the table")
    fun `afterwards only the plays are left to log`() {
        val address = plan()
        val root = game("Root")
        nights.propose(night, root)
        browserOf(anna).answer(address, "YES")
        browserOf(bram).answer(address, "NO")
        assertFalse("We play this one" in me.see(address))

        clock.forward(Duration.ofDays(5))
        assertContains(browserOf(anna).see("/"), "Game night on")
        assertEquals("$address?answered", browserOf(anna).answer(address, "YES").redirectedUrl)
        assertContains(me.see(address), "We play this one")
        assertContains(me.see(address), "href=\"/suggestions?")

        clock.forward(Duration.ofDays(1))
        assertEquals(listOf(404, 404), listOf(browserOf(anna).answer(address, "NO"), browserOf(anna).vote(address, root)).map { it.status })
        assertFalse("toggle" in browserOf(anna).see(address))
        assertFalse("Game night on" in browserOf(anna).see("/"))
        val link = Regex("href=\"(/games/$root/plays/new[^\"]*)\"").find(me.see(address))!!.groupValues[1].replace("&amp;", "&")
        val form = me.see(link)
        assertContains(form, "value=\"2027-01-15\"")
        val chosen = Regex("<input[^>]*name=\"players\"[^>]*>").findAll(form).map { it.value }.filter { "checked" in it }.map { it.substringAfter("value=\"").substringBefore('"').toLong() }.toSet()
        assertEquals(setOf(owner.id, anna.id), chosen)
        assertContains(textOf(me.see("/nights")), Regex("15 January 2027 .*Bij mij .*1 game on the list"))
    }

    private fun Browser.bring(address: String, name: String) = post("$address/brought", "name" to name)

    private fun broughtGame(name: String) = otherGames.all().single { it.name == name }.id

    @Test
    @Covers("game-nights / Bram brings Heat", "game-nights / Stays at home", "game-nights / Played his game")
    fun `a guest brings a game of his own`() {
        val address = plan()
        val (annasPhone, bramsPhone) = browserOf(anna) to browserOf(bram)
        nights.propose(night, game("Azul"))
        repeat(2) { assertEquals("$address#voting", bramsPhone.bring(address, " Heat & Dust ").redirectedUrl) }
        val heat = broughtGame("Heat & Dust")
        annasPhone.vote(address, heat)
        assertEquals(listOf("Heat &amp; Dust", "Azul"), namesOn(annasPhone.see(address)))
        listOf(annasPhone to "Bram brings it", me to "Bram brings it", bramsPhone to "You bring it").forEach { (browser, text) -> assertContains(browser.see(address), text) }
        assertFalse("Leave it at home" in annasPhone.see(address))
        assertEquals(404, annasPhone.get("/games/$heat").status)

        bramsPhone.answer(address, "NO")
        assertEquals(listOf("Azul"), namesOn(annasPhone.see(address)))
        assertFalse("Bring a game" in bramsPhone.see(address))
        assertEquals(404, bramsPhone.bring(address, "Root").status)
        bramsPhone.answer(address, "YES")
        assertEquals(setOf(anna.id), night.votesFor(heat))

        clock.forward(Duration.ofDays(5))
        val link = Regex("href=\"(/plays/new\\?game=[^\"]*)\"").find(me.see(address))!!.groupValues[1].replace("&amp;", "&")
        assertEquals("/plays/new?game=Heat%20%26%20Dust&date=2027-01-15&players=${bram.id}&players=${owner.id}", link)
        assertContains(me.see(link), "value=\"Heat &amp; Dust\"")
        me.post("/plays/new", "game" to "Heat & Dust", "date" to "2027-01-15")
        me.post("$address/delete")
        assertEquals(heat, plays.all().single().gameId, "still in the journal after the evening is gone")
    }

    @Test
    @Covers("game-nights / Jonathan has it already", "game-nights / One is enough")
    fun `says why a game cannot come along`() {
        val address = plan()
        val (annasPhone, bramsPhone) = browserOf(anna) to browserOf(bram)
        game("Azul")
        bramsPhone.bring(address, "Heat")
        listOf("azul" to "Jonathan has that one already", "HEAT" to "Somebody else brings that one", "boardgamegeek.com/boardgame/5" to "Type the name", " " to "Fill in the name", "x".repeat(151) to "at most 150").forEach { (name, problem) ->
            val response = annasPhone.bring(address, name)
            assertEquals(422, response.status)
            assertContains(response.contentAsString, problem)
        }
        nights.propose(night, games.all().single().id)
        assertContains(annasPhone.bring(address, "Azul").contentAsString, "on the list already")
        listOf("One", "Two", "https://boardgamegeek.com/boardgame/3/three").forEach { annasPhone.bring(address, it) }
        assertContains(annasPhone.bring(address, "Four").contentAsString, "value=\"Four\"")
        assertContains(annasPhone.see(address), "href=\"https://boardgamegeek.com/boardgame/3\"")
        assertEquals(listOf(404, 404), listOf(me.bring(address, "Four"), browserOf(friend("Cato")).bring(address, "Four")).map { it.status })

        bramsPhone.answer(address, "NO")
        annasPhone.post("$address/brought/${broughtGame("One")}/remove")
        annasPhone.post("$address/brought/${broughtGame("Heat")}/remove")
        annasPhone.bring(address, "heat")
        assertEquals(listOf("Two", "Three", "Heat"), otherGames.all().map { it.name }.sortedByDescending { it.first() })
        assertTrue(night.isBroughtBy(anna, broughtGame("Heat")))

        me.post("$address/edit", "date" to "2027-01-15", "guests" to "${bram.id}")
        assertEquals(emptyList(), otherGames.all())
        bramsPhone.answer(address, "YES")
        bramsPhone.bring(address, "Heat")
        me.post("$address/delete")
        assertEquals(emptyList(), otherGames.all())
    }

    @Test
    @Covers("game-nights / What Jonathan thinks of it")
    fun `a game that a guest brings tells nothing about the owner`() {
        val address = plan()
        val (annasPhone, bramsPhone) = browserOf(anna) to browserOf(bram)
        me.post("/plays/new", "game" to "Heat", "date" to "2027-01-10", "minutes" to "120")
        me.post("/journal/${broughtGame("Heat")}/score", "year" to "2027", "score" to "3")
        bramsPhone.bring(address, "Heat")
        listOf(annasPhone, me).forEach { assertFalse("class=\"stars\"" in it.see(address) || Regex("Played 1|120|2h") in textOf(it.see(address))) }

        games.setStatus(game(GameDetails("Azul", bggId = 12)), Status.SOLD, withExpansions = false)
        assertEquals("$address#voting", bramsPhone.bring(address, "https://boardgamegeek.com/boardgame/12/azul").redirectedUrl)

        game(GameDetails("Ra", bggId = 7))
        bramsPhone.bring(address, "https://boardgamegeek.com/boardgame/99/ra")
        clock.forward(Duration.ofDays(5))
        val page = me.see(address)
        assertContains(page, "/plays/new?game=https%3A%2F%2Fboardgamegeek.com%2Fboardgame%2F99&amp;")
        assertFalse("/stopwatch?" in page)
        clock.forward(Duration.ofDays(1))
        assertFalse("id=\"bring\"" in bramsPhone.see(address))
        assertEquals(404, bramsPhone.bring(address, "Late").status)
    }

    @Test
    fun `games that guests bring take no place of the eight`() {
        val address = plan()
        browserOf(bram).bring(address, "Heat")
        (1..7).forEach { nights.propose(night, game("Game $it")) }
        assertFalse("The list is full" in me.see(address))
    }

    @Test
    fun `a game that comes to the shelf keeps its place on the list`() {
        val address = plan()
        browserOf(bram).bring(address, "Heat")
        browserOf(anna).vote(address, broughtGame("Heat"))
        nights.choose(night, broughtGame("Heat"), chosen = true)
        val heat = game("Heat")
        assertEquals(mapOf(heat to setOf(anna.id)) to emptyMap(), night.votes to night.brought)
        assertEquals(setOf(heat), night.chosen)

        browserOf(bram).bring(address, "Heavy Rain")
        games.add(GameDetails("Heavy Rain"), heat)
        assertEquals(setOf(heat), night.votes.keys, "an expansion is not on the list")
    }
}
