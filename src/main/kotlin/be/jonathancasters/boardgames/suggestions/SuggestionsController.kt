package be.jonathancasters.boardgames.suggestions

import be.jonathancasters.boardgames.games.ComplexityLevel
import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.GameView
import be.jonathancasters.boardgames.games.GameViews
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.games.averageText
import be.jonathancasters.boardgames.interest.Interests
import be.jonathancasters.boardgames.loans.Loans
import be.jonathancasters.boardgames.people.Initials
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.PlayCalendar
import be.jonathancasters.boardgames.plays.Plays
import be.jonathancasters.boardgames.ratings.Ratings
import org.springframework.context.MessageSource
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.util.UriComponentsBuilder
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MOST_GUESTS = 20

@Controller
class SuggestionsController(
    private val games: Games,
    private val gameViews: GameViews,
    private val plays: Plays,
    private val ratings: Ratings,
    private val calendar: PlayCalendar,
    private val loans: Loans,
    private val interests: Interests,
    private val texts: MessageSource,
) {
    data class Opinion(val name: String, val initials: Initials?, val score: String, val isGuess: Boolean)

    data class Wanted(val game: Game, val people: List<Person>)

    data class IdeaView(val game: GameView, val opinions: List<Opinion>, val reasons: List<String>, val playAddress: String)

    /** The form always sends the number of guests, even when it is empty. */
    @GetMapping("/suggestions")
    fun suggest(
        @RequestParam players: Set<Long>?,
        @RequestParam guests: String?,
        @RequestParam minutes: Int?,
        @RequestParam complexity: ComplexityLevel?,
        @ModelAttribute("me") me: Owner,
        model: Model,
        locale: Locale,
    ): String {
        val everyone = plays.peopleByLastPlay().sortedBy { it !is Owner }
        val isAsked = guests != null || players != null
        val chosen = if (isAsked) players.orEmpty() else setOf(me.id)
        val table = Table(everyone.filter { it.id in chosen }, (guests?.trim()?.toIntOrNull() ?: 0).coerceIn(0, MOST_GUESTS), minutes?.takeIf { it > 0 }, complexity)
        model.addAttribute("everyone", everyone)
        model.addAttribute("table", table)
        model.addAttribute("ownerName", me.firstName)
        model.addAttribute("isAsked", isAsked)
        val wanted = interests.perGame()
        if (!isAsked) {
            model.addAttribute("wanted", games.all().filter { it.isInCollection && it.id in wanted }.map { Wanted(it, wanted.getValue(it.id)) }.sortedByDescending { it.people.size })
            return "suggestions"
        }

        val suggestions = if (table.people.isEmpty()) null else Suggestions(table, games.all(), ratings.perGame(), plays.all(), calendar.today(), loans.all(), wanted)
        val words = Words(gameViews.seenBy(me, locale), table, locale)
        model.addAttribute("suggestions", suggestions)
        model.addAttribute("best", suggestions?.best?.let(words::of))
        model.addAttribute("familiar", suggestions?.familiar?.map(words::of))
        model.addAttribute("unknown", suggestions?.new?.map(words::of))
        return "suggestions"
    }

    /** Puts the reasons for an idea in the language of the owner. */
    private inner class Words(private val views: GameViews.SeenBy, private val table: Table, private val locale: Locale) {
        private val clearNames = table.people.associateWith { person ->
            if (table.people.count { it.firstName.equals(person.firstName, ignoreCase = true) } == 1) person.firstName else person.name
        }

        fun of(idea: Idea) = IdeaView(
            game = views.of(idea.game),
            opinions = idea.expected.map { Opinion(clearNames.getValue(it.person), it.person.initials, if (it.isGuess) averageText(it.score.toBigDecimal(), locale) else "${it.score.toInt()}", it.isGuess) },
            reasons = listOfNotNull(
                idea.wantedBy.ifEmpty { null }?.let { say(if (it.size == 1) "wanted.one" else "wanted", listed(it)) },
                idea.broughtBy?.let { say("brought", clearNames.getValue(it)) },
                idea.expansion?.let { say("with-expansion", it.name) },
                if (idea.isNew) say("new.all") else idea.newFor.ifEmpty { null }?.let { say("new.for", listed(it)) },
            ) + idea.favourites.map { (favourite, people) -> say(if (people.size == 1) "like.one" else "like", favourite.name, listed(people)) } +
                listOfNotNull(idea.lastPlayed?.let { say("last-played", dayText(it)) }),
            playAddress = UriComponentsBuilder.fromPath("/games/${idea.game.id}/plays/new").queryParam("players", table.people.map { it.id })
                .apply { idea.expansion?.let { queryParam("expansions", it.id) } }.toUriString(),
        )

        private fun listed(people: List<Person>): String {
            val names = people.map(clearNames::getValue)
            return if (names.size < 2) names.single() else say("and", names.dropLast(1).joinToString(", "), names.last())
        }

        private fun dayText(day: LocalDate) = day.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))

        private fun say(key: String, vararg details: Any): String = texts.getMessage("suggestions.$key", details, locale)
    }
}
