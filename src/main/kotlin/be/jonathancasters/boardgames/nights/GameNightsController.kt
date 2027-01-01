package be.jonathancasters.boardgames.nights

import arrow.core.Either
import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.access.Invites
import be.jonathancasters.boardgames.games.GameView
import be.jonathancasters.boardgames.games.GameViews
import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.games.rangeText
import be.jonathancasters.boardgames.interest.Interests
import be.jonathancasters.boardgames.loans.Loans
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Initials
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.people.clearNames
import be.jonathancasters.boardgames.plays.PlayCalendar
import be.jonathancasters.boardgames.plays.Plays
import be.jonathancasters.boardgames.plays.Playtimes
import be.jonathancasters.boardgames.stopwatch.Stopwatch
import be.jonathancasters.boardgames.ratings.Ratings
import be.jonathancasters.boardgames.suggestions.Suggestions
import be.jonathancasters.boardgames.suggestions.Table
import be.jonathancasters.boardgames.suggestions.expansionFor
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.util.UriComponentsBuilder
import java.util.Locale

private const val MOST_PAST_NIGHTS = 10

@Controller
class GameNightsController(
    private val nights: GameNights,
    private val games: Games,
    private val gameViews: GameViews,
    private val people: People,
    private val invites: Invites,
    private val plays: Plays,
    private val stopwatch: Stopwatch,
    private val ratings: Ratings,
    private val loans: Loans,
    private val interests: Interests,
    private val calendar: PlayCalendar,
    private val settings: AppSettings,
) {
    data class GuestView(val id: Long, val name: String, val initials: Initials, val answer: Answer?, val canSignIn: Boolean)

    /** Friends see how many votes a game has, and the owner also whose. */
    data class Choice(val game: GameView, val votes: Int, val voters: List<String>, val isMine: Boolean, val isChosen: Boolean, val expansion: String?, val playAddress: String, val timeAddress: String, val minutes: String?)

    data class Offer(val id: Long, val name: String, val expansion: String?)

    @GetMapping("/nights")
    fun list(@ModelAttribute("me") me: Person, model: Model): String {
        val (past, coming) = nights.all().filter { it.isFor(me) }.partition { it.date.isBefore(calendar.today()) }
        model.addAttribute("coming", coming)
        model.addAttribute("past", if (me is Owner) past.reversed().take(MOST_PAST_NIGHTS) else emptyList())
        model.addAttribute("ownerName", people.owner().firstName)
        return "nights"
    }

    @GetMapping("/nights/new")
    fun ask(model: Model): String = showForm(NightForm(), null, null, model)

    @PostMapping("/nights")
    fun plan(form: NightForm, model: Model, response: HttpServletResponse): Any =
        save(form, null, model, response) { nights.plan(it) }

    @GetMapping("/nights/{id}/edit")
    fun edit(@PathVariable id: Long, model: Model): String {
        val night = nights.find(id) ?: notFound()
        return showForm(NightForm(night), night, null, model)
    }

    @PostMapping("/nights/{id}/edit")
    fun change(@PathVariable id: Long, form: NightForm, model: Model, response: HttpServletResponse): Any {
        val night = nights.find(id) ?: notFound()
        return save(form, night, model, response) { nights.change(night, it); id }
    }

    @PostMapping("/nights/{id}/delete")
    fun cancel(@PathVariable id: Long): Any {
        nights.cancel(id)
        return goTo("/nights")
    }

    @GetMapping("/nights/{id:\\d+}")
    fun show(@PathVariable id: Long, @ModelAttribute("me") me: Person, model: Model, locale: Locale): String =
        showNight(nightFor(me, id), me, model, locale)

    @PostMapping("/nights/{id}/answer")
    fun answer(@PathVariable id: Long, @RequestParam answer: Answer, @ModelAttribute("me") me: Person): Any {
        nights.answer(openNightFor(me, id), me as? Friend ?: notFound(), answer)
        return goTo("/nights/$id?answered")
    }

    @PostMapping("/nights/{id}/games/{game}/vote")
    fun vote(@PathVariable id: Long, @PathVariable game: Long, @RequestParam up: Boolean, @ModelAttribute("me") me: Person): Any {
        nights.vote(openNightFor(me, id), me, game, up)
        return goTo("/nights/$id")
    }

    @PostMapping("/nights/{id}/games")
    fun propose(@PathVariable id: Long, @RequestParam game: Long): Any {
        val chosen = games.find(game)?.takeIf { it.isInCollection && !it.isExpansion } ?: notFound()
        nights.propose(nights.find(id) ?: notFound(), chosen.id)
        return goTo("/nights/$id#games")
    }

    @PostMapping("/nights/{id}/games/{game}/choose")
    fun choose(@PathVariable id: Long, @PathVariable game: Long, @RequestParam chosen: Boolean): Any {
        nights.choose(nights.find(id) ?: notFound(), game, chosen)
        return goTo("/nights/$id")
    }

    @PostMapping("/nights/{id}/games/{game}/remove")
    fun withdraw(@PathVariable id: Long, @PathVariable game: Long): Any {
        nights.withdraw(nights.find(id) ?: notFound(), game)
        return goTo("/nights/$id#games")
    }

    private fun save(form: NightForm, current: GameNight?, model: Model, response: HttpServletResponse, save: (NightDetails) -> Long): Any =
        when (val details = form.toDetails(friends(), calendar.today(), current)) {
            is Either.Right -> goTo("/nights/${save(details.value)}")
            is Either.Left -> {
                response.status = HttpStatus.UNPROCESSABLE_CONTENT.value()
                showForm(form, current, details.value, model)
            }
        }

    private fun showForm(form: NightForm, night: GameNight?, problem: NightProblem?, model: Model): String {
        model.addAttribute("form", form)
        model.addAttribute("night", night)
        model.addAttribute("problem", problem)
        model.addAttribute("friends", friends())
        model.addAttribute("today", calendar.today())
        return "night-form"
    }

    private fun showNight(night: GameNight, me: Person, model: Model, locale: Locale): String {
        val (expansions, baseGames) = games.all().filter { it.isInCollection }.partition { it.isExpansion }
        val onShelf = baseGames.associateBy { it.id }
        val views = gameViews.seenBy(me, locale)
        val listed = night.ranked { id -> onShelf[id]?.let { views.ratingsOf(it).average } }.mapNotNull(onShelf::get)
        val names = clearNames(night.guests.map { it.friend } + people.owner())
        val players = night.guests.filter { it.answer == Answer.YES }.map { it.friend.id } + people.owner().id
        val links = invites.all()
        val playtimes = Playtimes(plays.all())
        fun minutesOf(game: Game) = playtimes.of(game.id, night.expected.size + 1) ?: game.details.playtime
        model.addAttribute("night", night)
        model.addAttribute("isOver", isOver(night))
        model.addAttribute("canVote", !isOver(night) && night.answerOf(me) != Answer.NO)
        model.addAttribute("canLog", !night.date.isAfter(calendar.today()) && !night.date.isBefore(calendar.start))
        if (me is Owner) {
            model.addAttribute("timed", stopwatch.view(games))
            // A long evening ends after midnight
            model.addAttribute("canTime", night.date in maxOf(calendar.today().minusDays(1), calendar.start)..calendar.today() && stopwatch.now() == null)
        }
        model.addAttribute("myAnswer", night.answerOf(me))
        model.addAttribute("ownerName", people.owner().firstName)
        model.addAttribute("guests", night.guests.map { GuestView(it.friend.id, it.friend.name, it.friend.initials, it.answer, it.friend.id in links) })
        model.addAttribute("choices", listed.map { game ->
            val voters = night.votesFor(game.id)
            val needed = expansionFor(night.expected.size + 1, game, expansions.filter { it.baseGameId == game.id })
            Choice(
                game = views.of(game),
                votes = voters.size,
                voters = if (me is Owner) voters.mapNotNull(names::get).sorted() else emptyList(),
                isMine = me.id in night.votes.getValue(game.id),
                isChosen = game.id in night.chosen,
                expansion = needed?.name,
                playAddress = UriComponentsBuilder.fromPath("/games/${game.id}/plays/new").queryParam("date", night.date).with(players, needed),
                timeAddress = UriComponentsBuilder.fromPath("/stopwatch").queryParam("game", game.id).with(players, needed),
                minutes = minutesOf(game)?.let(::rangeText),
            )
        })
        val chosen = listed.filter { it.id in night.chosen }
        val counted = chosen.ifEmpty { listed }
        val lasting = counted.associateWith(::minutesOf)
        val length = EveningLength.of(lasting.values.toList())
        model.addAttribute("hasChosen", chosen.isNotEmpty())
        model.addAttribute("length", length)
        model.addAttribute("unknownLength", lasting.filterValues { it == null }.keys.map { it.name })
        model.addAttribute("ends", night.time?.let { length?.endsBetween(it) })
        if (me is Owner && !isOver(night)) {
            model.addAttribute("link", settings.linkTo("/nights/${night.id}"))
            model.addAttribute("hasRoom", listed.size < GameNight.MOST_GAMES)
            model.addAttribute("ideas", ideasFor(night, me))
            model.addAttribute("others", onShelf.values.filter { it.id !in night.votes }.sortedBy { it.name.lowercase() })
            model.addAttribute("suggestionsAddress", UriComponentsBuilder.fromPath("/suggestions").queryParam("players", listOf(me.id) + night.expected.map { it.id }).queryParam("guests", 0).queryParam("date", night.date).toUriString())
        }
        return "night"
    }

    private fun UriComponentsBuilder.with(players: List<Long>, expansion: Game?): String =
        queryParam("players", players).apply { expansion?.let { queryParam("expansions", it.id) } }.toUriString()

    /** What suits who probably comes, on that day. */
    private fun ideasFor(night: GameNight, me: Owner): List<Offer> {
        val suggestions = Suggestions(Table(listOf(me) + night.expected), games.all(), ratings.perGame(), plays.all(), night.date, loans.all(), interests.perGame(), chosen = night.votes.keys)
        return (listOfNotNull(suggestions.best) + suggestions.familiar + suggestions.new).map { Offer(it.game.id, it.game.name, it.expansion?.name) }
    }

    private fun nightFor(me: Person, id: Long): GameNight = nights.find(id)?.takeIf { it.isFor(me) } ?: notFound()

    private fun openNightFor(me: Person, id: Long): GameNight = nightFor(me, id).takeUnless { isOver(it) } ?: notFound()

    private fun isOver(night: GameNight) = night.date.isBefore(calendar.today())

    private fun friends() = plays.peopleByLastPlay().filterIsInstance<Friend>()
}
