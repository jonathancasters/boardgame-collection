package be.jonathancasters.boardgames.suggestions

import be.jonathancasters.boardgames.bgg.Kinds
import be.jonathancasters.boardgames.bgg.SharedWords
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.bgg.PlayersPoll
import be.jonathancasters.boardgames.games.ComplexityLevel
import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.Status
import be.jonathancasters.boardgames.loans.KnownBorrower
import be.jonathancasters.boardgames.loans.Loan
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.Play
import be.jonathancasters.boardgames.plays.PlayDetails
import be.jonathancasters.boardgames.ratings.GameRatings
import be.jonathancasters.boardgames.ratings.Opinion
import be.jonathancasters.boardgames.ratings.Rating
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val WORKERS = "Worker Placement"
private const val PARTY = "Party Game"

class SuggestionsTest {
    private val jonathan = Owner(1, "Jonathan", null)
    private val anna = Friend(2, "Anna", null)
    private val bram = Friend(3, "Bram", null)
    private val cato = Friend(4, "Cato", null)
    private val today = LocalDate.of(2027, 6, 15)

    private fun game(name: String, players: IntRange? = 1..8, mechanism: String = WORKERS, minutes: IntRange? = null, complexity: String? = null, status: Status = Status.OWNED, base: Game? = null, tags: Set<Long> = emptySet()) =
        Game(name.hashCode().toLong(), name, base?.id, status, GameDetails(name, players, minutes, complexity?.toBigDecimal(), tagIds = tags), Kinds(mechanisms = setOf(mechanism)))

    private val words = SharedWords(emptyList())
    private val azul = game("Azul")
    private val root = game("Root")

    private fun Game.scored(vararg scores: Pair<Person, Int>) = id to GameRatings(scores.map { (person, score) -> Rating(person, Opinion(score, null)) })

    private fun Game.played(date: LocalDate, vararg players: Person, times: Int = 1) = Play(0, id, PlayDetails(date, times, playerIds = players.map { it.id }.toSet()))

    private fun suggest(table: Table, games: List<Game>, vararg ratings: Pair<Long, GameRatings>, plays: List<Play> = emptyList()) =
        Suggestions(table, games, ratings.toMap(), plays, today)

    /** The best first, then what is known, then what is new. */
    private val Suggestions.names get() = (listOfNotNull(best) + familiar + new).map { it.game.name }

    private val both = Table(listOf(anna, bram))

    @Test
    @Covers("game-suggestions / Five players", "game-suggestions / Four at the table", "game-suggestions / Unknown number of players")
    fun `suggests only games for this number of players`() {
        val games = listOf(game("Azul", 2..4), game("Codenames", 2..8), game("Root", null), game("Coup", 2..8, status = Status.SOLD), game("Pandemic", 2..5, status = Status.FOR_SALE))
        val five = suggest(Table(listOf(jonathan, anna, bram), guests = 2), games)
        assertEquals(setOf("Codenames", "Pandemic"), five.names.toSet())
        assertEquals(listOf("Root"), five.incomplete.map { it.name })
        assertEquals(setOf("Azul", "Codenames", "Pandemic"), suggest(Table(listOf(jonathan, anna, bram), guests = 1), games).names.toSet())
        assertEquals(emptyList(), suggest(Table(listOf(jonathan)), games).names)

        val unknown = game("Unknown", null)
        val bigger = game("Bigger", 5..6, base = unknown)
        assertEquals(listOf("Unknown"), suggest(Table(listOf(jonathan), guests = 3), listOf(unknown, bigger)).incomplete.map { it.name })
        assertEquals(listOf("Unknown"), suggest(Table(listOf(jonathan), guests = 4), listOf(unknown, bigger)).names)
    }

    @Test
    @Covers("game-suggestions / Room for one more")
    fun `an expansion makes room for more people`() {
        val everdell = game("Everdell", 1..4)
        val newleaf = game("Newleaf", 1..6, base = everdell)
        fun ideaFor(size: Int, vararg games: Game) = suggest(Table(listOf(jonathan), guests = size - 1), games.toList()).best
        assertEquals(newleaf, ideaFor(5, everdell, newleaf)?.expansion)
        assertNull(ideaFor(4, everdell, newleaf)?.expansion)
        assertNull(ideaFor(7, everdell, newleaf))
        assertNull(ideaFor(5, everdell, newleaf.copy(status = Status.SOLD)))
    }

    @Test
    @Covers("game-suggestions / Somebody else has it", "game-suggestions / The borrower comes along")
    fun `a lent game only comes with who has it`() {
        val loan = Loan(azul.id, KnownBorrower(bram), today)
        fun with(vararg people: Person) = Suggestions(Table(people.toList()), listOf(azul, root), emptyMap(), emptyList(), today, listOf(loan))
        with(jonathan, anna).run {
            assertEquals(listOf("Root"), names)
            assertEquals(listOf(Away(azul, loan)), away)
        }
        with(jonathan, bram).run {
            assertEquals(setOf("Azul", "Root"), names.toSet())
            assertEquals(mapOf("Azul" to bram, "Root" to null), (listOf(best!!) + familiar + new).associate { it.game.name to it.broughtBy })
            assertEquals(emptyList(), away)
        }
    }

    @Test
    @Covers("game-suggestions / Asked for", "game-suggestions / Not with other people", "game-suggestions / Again already")
    fun `what somebody at the table asked for comes first`() {
        fun with(table: Table, vararg asked: Pair<Game, List<Person>>, plays: List<Play> = emptyList(), scores: Map<Long, GameRatings> = mapOf(azul.scored(anna to 8))) =
            Suggestions(table, listOf(azul, root), scores, plays, today, interests = asked.associate { (game, people) -> game.id to people })
        assertEquals("Azul", with(both).best?.game?.name)
        val asked = with(both, root to listOf(anna, cato)).best!!
        assertEquals("Root" to listOf(anna), asked.game.name to asked.wantedBy)
        assertEquals("Azul", with(both, root to listOf(cato)).best?.game?.name)

        val yesterday = listOf(root.played(today.minusDays(1), anna, bram))
        assertEquals(listOf("Root"), with(both, plays = yesterday).resting.map { it.game.name })
        assertEquals(emptyList(), with(both, root to listOf(anna), plays = yesterday).resting)
        assertEquals("Root", with(both, root to listOf(anna, bram), plays = yesterday).best?.game?.name)

        val hated = mapOf(root.scored(anna to 2, bram to 7))
        assertEquals(emptyList(), with(both, root to listOf(anna), scores = hated).disliked)
        assertEquals(listOf(root), with(both, root to listOf(bram), scores = hated).disliked)
    }

    @Test
    @Covers("game-suggestions / Short evening", "game-suggestions / Might take too long")
    fun `keeps to the time and complexity that were asked`() {
        val games = listOf(
            game("Azul", minutes = 30..60, complexity = "3"), game("Root", minutes = 45..61, complexity = "3"), game("Brass", minutes = 60..60, complexity = "3.1"),
            game("Coup", minutes = null, complexity = "1"), game("Skull", minutes = 15..15, complexity = null), game("Arcs", minutes = 90..90),
        )
        val short = suggest(Table(listOf(anna), minutes = 60, hardest = ComplexityLevel.NORMAL), games)
        assertEquals(listOf("Azul"), short.names)
        assertEquals(listOf("Coup", "Skull"), short.incomplete.map { it.name }, "Arcs is too long whatever its complexity")
        assertEquals(emptyList(), suggest(Table(listOf(anna)), games).incomplete)
    }

    @Test
    @Covers("game-suggestions / Loved by both", "game-suggestions / Nobody bored", "game-suggestions / Somebody would hate it")
    fun `pleases the whole table`() {
        val games = listOf(root, azul)
        assertEquals(listOf("Azul", "Root"), suggest(both, games, azul.scored(anna to 9, bram to 9), root.scored(anna to 6, bram to 6)).names)
        assertEquals(listOf("Azul", "Root"), suggest(both, games, azul.scored(anna to 8, bram to 8), root.scored(anna to 10, bram to 7)).names, "although Root has the higher average")
        assertEquals(listOf("Azul", "Root"), suggest(both, games, azul.scored(anna to 6, bram to 6), root.scored(anna to 10, bram to 4)).names)
        val hated = arrayOf(azul.scored(anna to 5, bram to 4), root.scored(anna to 10, bram to 3))
        assertEquals(listOf("Azul"), suggest(both, games, *hated).names)
        assertEquals(listOf("Root"), suggest(both, games, *hated).disliked.map { it.name })
        assertEquals("Root", suggest(Table(listOf(anna)), games, *hated).names.first())
    }

    @Test
    @Covers("game-suggestions / Looks like a favourite")
    fun `guesses from games that look alike`() {
        val scored = listOf(game("Everdell", complexity = "2.8"), game("Lacerda", complexity = "4"), game("Codenames", mechanism = PARTY, complexity = "1.3"), game("Dixit", mechanism = PARTY, complexity = "1.2"))
        val (agricola, wavelength) = game("Agricola", complexity = "3") to game("Wavelength", mechanism = PARTY, complexity = "1.1")
        val ratings = scored.mapIndexed { index, game -> game.scored(anna to if (index < 2) 9 else 4) }.toTypedArray()
        val expected = Expectations(scored + agricola + wavelength, ratings.toMap())
        val (worker, party) = expected.of(anna, agricola) to expected.of(anna, wavelength)
        assertTrue(worker.isGuess && worker.score > 7 && party.score < 6, "$worker $party")
        assertEquals("Everdell", expected.favouriteLike(agricola, anna)?.name)
        assertNull(expected.favouriteLike(wavelength, anna))
        assertEquals(Expectation(anna, 9.0, isGuess = false), expected.of(anna, scored.first()))

        val names = suggest(Table(listOf(anna)), scored + wavelength + agricola, *ratings).names
        assertTrue(names.indexOf("Agricola") < names.indexOf("Wavelength"), "$names")
    }

    @Test
    @Covers("game-suggestions / Same taste")
    fun `listens more to people with the same taste`() {
        val common = (1..4).map { game("Common $it", mechanism = PARTY, complexity = "1") }
        val ratings = common.mapIndexed { index, game -> if (index % 2 == 0) game.scored(anna to 9, bram to 9, cato to 4) else game.scored(anna to 4, bram to 4, cato to 9) } +
            root.scored(bram to 9) + azul.scored(cato to 9)
        val expected = Expectations(common + root + azul, ratings.toMap())
        assertTrue(expected.of(anna, root).score > expected.of(anna, azul).score + 0.5)
    }

    @Test
    fun `corrects for people who always score high`() {
        val others = (1..6).map { game("Other $it", mechanism = PARTY) }
        val expected = Expectations(others + root + azul, (others.map { it.scored(bram to 10, cato to 5) } + root.scored(bram to 10) + azul.scored(cato to 7)).toMap())
        assertTrue(expected.of(anna, azul).score > expected.of(anna, root).score)
    }

    @Test
    @Covers("game-suggestions / Only what everybody has")
    fun `what many games have says little`() {
        fun kinds(vararg mechanisms: String) = Kinds(mechanisms = mechanisms.toSet())
        val (wonders, pandemic) = kinds("Hand Management", "Set Collection", "Closed Drafting", "Income") to kinds("Hand Management", "Set Collection", "Cooperative Game", "Trading")
        val shelf = listOf(wonders, pandemic) + List(4) { kinds("Hand Management", "Set Collection", "Word $it") }
        assertEquals(0.4, SharedWords(shelf).likeness(wonders, pandemic), 0.001)
        assertEquals(1.0, SharedWords(shelf.take(4)).likeness(wonders, pandemic), "too few games to know")
        assertEquals(1.0, SharedWords(shelf + List(20) { kinds() }).likeness(wonders, pandemic), "not that many games")
    }

    @Test
    @Covers("game-suggestions / Shares a few things")
    fun `the more two games share, the more alike they are`() {
        fun kinds(vararg mechanisms: String) = Kinds(setOf("Animals"), mechanisms.toSet())
        val everdell = kinds("Worker Placement", "Open Drafting", "Set Collection")
        assertEquals(listOf(1.0, 1.0, 0.5, 0.0, 0.0), listOf(everdell, kinds("Worker Placement", "Dice Rolling", "Income"), Kinds(setOf("Animals"), setOf("A", "B", "C")), Kinds(setOf("Economic")), Kinds()).map { words.likeness(everdell, it) })
        assertEquals(0.0, words.likeness(Kinds(), Kinds()))
    }

    @Test
    @Covers("game-suggestions / Best with two", "game-suggestions / Needs an expansion")
    fun `prefers a game that is good with this many players`() {
        fun Game.numbered(id: Int) = copy(details = details.copy(bggId = id))
        val games = listOf(azul.numbered(1), root.numbered(2), game("Coup").numbered(3))
        val scores = arrayOf(azul.scored(anna to 7, bram to 7), root.scored(anna to 8, bram to 8), games[2].scored(anna to 7, bram to 7))
        val polls = mapOf(1 to PlayersPoll(best = setOf(2)), 2 to PlayersPoll(worst = setOf(2)), 3 to PlayersPoll(best = setOf(3), worst = setOf(4)))
        fun of(shelf: List<Game>) = Suggestions(both, shelf, scores.toMap(), emptyList(), today, polls = polls)
        assertEquals(listOf("Azul", "Coup", "Root"), of(games).names)
        assertEquals(listOf(Crowd.BEST, null, Crowd.WORST), of(games).let { listOfNotNull(it.best) + it.familiar }.map { it.crowd })

        val everdell = game("Everdell", players = 3..4).numbered(1)
        assertNull(of(listOf(everdell, game("For two", players = 2..2, base = everdell))).best!!.crowd)
    }

    @Test
    fun `games are alike in what they share`() {
        val one = game("One", complexity = "2", tags = setOf(1, 2))
        assertEquals(1.0, words.likeness(one, one), 0.001)
        assertEquals(0.5 + 0.15 + 0.2 / 3, words.likeness(one, game("Two", complexity = "3", tags = setOf(2, 3))), 0.001)
        assertEquals(0.3, words.likeness(one, game("Three", mechanism = PARTY, complexity = "2")), 0.001)
        assertEquals(0.0, words.likeness(one, game("Four", mechanism = PARTY, complexity = "4.5")), 0.001)
        assertEquals(0.5, words.likeness(game("Five"), game("Six")), 0.001)
    }

    @Test
    @Covers("game-suggestions / Played last week", "game-suggestions / They love it")
    fun `a game rests, and shorter when they love it`() {
        fun table(score: Int, weeksAgo: Long) = suggest(both, listOf(azul), azul.scored(anna to score, bram to score), plays = listOf(azul.played(today.minusWeeks(weeksAgo), anna, bram)))
        val resting = table(7, weeksAgo = 1)
        assertEquals(emptyList(), resting.names)
        assertEquals(listOf(Resting(azul, LocalDate.of(2027, 8, 8))), resting.resting)
        assertEquals(listOf("Azul"), table(9, weeksAgo = 3).names)
        assertEquals(emptyList(), table(9, weeksAgo = 3).resting)

        val play = LocalDate.of(2027, 1, 1)
        assertEquals(listOf("2027-01-15", "2027-02-01", "2027-03-01", "2027-03-01", "2027-05-01"), listOf(9.0, 8.0, 7.9, 6.0, 5.9).map { "${restAfter(play, it)}" })
        assertEquals(listOf("Azul"), table(9, weeksAgo = 2).names, "it can be played again on the last day of the rest")
    }

    @Test
    @Covers("game-suggestions / Other people")
    fun `rests only for who played it`() {
        val yesterday = today.minusDays(1)
        val plays = listOf(azul.played(yesterday, jonathan, anna))
        val ratings = arrayOf(azul.scored(jonathan to 8, anna to 8, bram to 8, cato to 8), root.scored(jonathan to 8, anna to 8, bram to 8, cato to 8))
        fun names(vararg people: Person) = suggest(Table(people.toList()), listOf(azul, root), *ratings, plays = plays).names
        assertEquals(listOf("Root", "Azul"), names(jonathan, bram, cato), "one of three is tired of it, so it moves down")
        assertEquals(listOf("Root", "Azul"), names(jonathan, bram))
        assertEquals(setOf("Azul", "Root"), names(bram, cato).toSet())
        assertEquals(listOf("Root"), names(jonathan, anna, bram))
        val logged = suggest(Table(listOf(jonathan)), listOf(azul), plays = listOf(azul.played(yesterday)))
        assertEquals(1, logged.resting.size, "a play without players is one of the owner")
    }

    @Test
    @Covers("game-suggestions / Equally good", "game-suggestions / Something new")
    fun `brings variety`() {
        val spring = today.minusMonths(3)
        val alone = Table(listOf(anna))
        val equal = arrayOf(azul.scored(anna to 8), root.scored(anna to 8))
        assertEquals(listOf("Root", "Azul"), suggest(alone, listOf(azul, root), *equal, plays = listOf(azul.played(spring, anna, times = 5))).names)
        assertEquals(8.0, suggest(alone, listOf(azul), azul.scored(anna to 8), plays = listOf(azul.played(today.minusYears(1), anna, times = 5))).best!!.points, 0.001, "a year ago no longer counts")
        assertEquals(listOf("Root", "Azul"), suggest(alone, listOf(azul, root), azul.scored(anna to 9), root.scored(anna to 8), plays = listOf(azul.played(spring, anna, times = 4))).names, "after a while, a favourite makes room")

        val known = (0..9).map { game("Known $it", mechanism = PARTY) }
        val unknown = listOf(game("New 1"), game("New 2"))
        val three = Table(listOf(jonathan, anna, bram))
        val suggestions = suggest(three, known + unknown, *known.map { it.scored(anna to 9) }.toTypedArray(), *unknown.map { it.scored(jonathan to 7) }.toTypedArray())
        assertEquals(3, suggestions.familiar.size)
        assertEquals(setOf("New 1", "New 2"), suggestions.new.map { it.game.name }.toSet())
        assertEquals(listOf(jonathan, bram), suggestions.best?.newFor)
    }

    @Test
    fun `without scores and plays, games take turns`() {
        val games = (1..20).map { game("Game $it") }
        val firsts = (0L..13L).map { Suggestions(both, games, emptyMap(), emptyList(), today.plusDays(it)) }
        assertTrue(firsts.map { it.best?.game }.toSet().size > 5)
        assertEquals(7, firsts.first().names.size)
        assertEquals(firsts.first().names, Suggestions(both, games.reversed(), emptyMap(), emptyList(), today).names, "the same all day")
    }

    @Test
    fun `adds up joy, rest, plays and what is new`() {
        fun points(table: Table, plays: List<Play>, vararg scores: Pair<Person, Int>) = suggest(table, listOf(azul), azul.scored(*scores), plays = plays).best!!.points
        assertEquals(7.5, points(both, emptyList(), anna to 9, bram to 7), 0.001)
        val three = Table(listOf(anna, bram, cato))
        val play = azul.played(today.minusDays(7), anna)
        assertEquals(9.0 - 3 * 0.5 / 3 - 0.3 / 3, points(three, listOf(play), anna to 9, bram to 9, cato to 9), 0.001)
        assertEquals(0.3, points(Table(listOf(anna)), emptyList()) - 6.5, 0.001)
    }

    @Test
    fun `tells when the table last played it`() {
        val plays = listOf(azul.played(today.minusMonths(8), anna), azul.played(today.minusMonths(6), bram), azul.played(today, cato))
        assertEquals(today.minusMonths(6), suggest(both, listOf(azul), plays = plays).best?.lastPlayed)
    }

    @Test
    @Covers("playtimes / Suggestion")
    fun `how long a game really took wins from the box`() {
        val brass = game("Brass", minutes = 45..90)
        val plays = listOf(200, 50, 55).mapIndexed { day, minutes -> Play(day + 1L, brass.id, PlayDetails(today.minusYears(1).plusDays(day.toLong()), playerIds = setOf(anna.id, bram.id), minutes = minutes)) }
        assertEquals(listOf("Brass"), suggest(Table(listOf(anna, bram), minutes = 60), listOf(brass), plays = plays).names)
        assertEquals(emptyList(), suggest(Table(listOf(anna), minutes = 60), listOf(brass), plays = plays).names)
    }
}
