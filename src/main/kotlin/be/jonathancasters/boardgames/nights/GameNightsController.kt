package be.jonathancasters.boardgames.nights

import arrow.core.Either
import be.jonathancasters.boardgames.bgg.BggForGuests
import be.jonathancasters.boardgames.bgg.GameCovers
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.games.coverAnswer
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.PlayCalendar
import be.jonathancasters.boardgames.plays.Plays
import be.jonathancasters.boardgames.web.askForCorrection
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import jakarta.servlet.http.HttpServletResponse
import java.util.Locale
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam

private const val MOST_PAST_NIGHTS = 10

@Controller
class GameNightsController(
    private val nights: GameNights,
    private val nightPage: NightPage,
    private val broughtGames: BroughtGames,
    private val bgg: BggForGuests,
    private val covers: GameCovers,
    private val games: Games,
    private val plays: Plays,
    private val calendar: PlayCalendar,
) {
    @GetMapping("/nights")
    fun list(@ModelAttribute("me") me: Person, model: Model): String {
        val (past, coming) = nights.all().filter { it.isFor(me) }.partition { it.date.isBefore(calendar.today()) }
        val onShelf = games.all().filter { it.isOnShelf }.map { it.id }.toSet()
        model.addAttribute("coming", coming.map { NightSummary(it, onShelf) })
        model.addAttribute("past", if (me is Owner) past.reversed().take(MOST_PAST_NIGHTS).map { NightSummary(it, onShelf) } else emptyList())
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
        nightPage.show(nightFor(me, id), me, model, locale)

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
        val chosen = games.findOnShelf(game) ?: notFound()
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

    @GetMapping("/nights/{id}/brought/suggestions")
    fun suggest(@PathVariable id: Long, @RequestParam(defaultValue = "") name: String, @ModelAttribute("me") me: Person, model: Model): String {
        nightToBringTo(me, id)
        model.addAttribute("suggestions", bgg.suggest(name))
        return "night :: suggestions"
    }

    /** Who picks nothing from BoardGameGeek brings the game as typed. */
    @PostMapping("/nights/{id}/brought")
    fun bring(
        @PathVariable id: Long,
        @RequestParam(defaultValue = "") name: String,
        @RequestParam("bgg") picked: Int?,
        @ModelAttribute("me") me: Person,
        model: Model,
        locale: Locale,
        response: HttpServletResponse,
    ): Any {
        val (night, friend) = nightToBringTo(me, id)
        return broughtGames.bring(id, friend, name, broughtGames.linkFor(name, picked)).fold(
            { problem ->
                response.askForCorrection()
                model.addAttribute("bringProblem", problem)
                model.addAttribute("typed", name)
                nightPage.show(night, me, model, locale)
            },
            { goTo("/nights/$id#voting") },
        )
    }

    @PostMapping("/nights/{id}/brought/{game}/remove")
    fun leaveAtHome(@PathVariable id: Long, @PathVariable game: Long, @ModelAttribute("me") me: Person): Any {
        val (night, friend) = nightToBringTo(me, id)
        if (night.isBroughtBy(friend, game)) nights.withdraw(night, game)
        return goTo("/nights/$id")
    }

    /** A game that a guest brings has no page of its own. */
    @GetMapping("/nights/{id}/games/{game}/cover")
    fun cover(@PathVariable id: Long, @PathVariable game: Long, @ModelAttribute("me") me: Person): ResponseEntity<ByteArray> {
        val night = nightFor(me, id)
        return coverAnswer(night.brought[game]?.takeIf { night.isComing(it.by) }?.link?.bggId?.let(covers::find) ?: notFound())
    }

    private fun nightToBringTo(me: Person, id: Long): Pair<GameNight, Friend> {
        val night = openNightFor(me, id)
        return night to ((me as? Friend)?.takeIf(night::isComing) ?: notFound())
    }

    private fun save(form: NightForm, current: GameNight?, model: Model, response: HttpServletResponse, save: (NightDetails) -> Long): Any =
        when (val details = form.toDetails(friends(), calendar.today(), current)) {
            is Either.Right -> goTo("/nights/${save(details.value)}")
            is Either.Left -> {
                response.askForCorrection()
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

    private fun nightFor(me: Person, id: Long): GameNight = nights.find(id)?.takeIf { it.isFor(me) } ?: notFound()

    private fun openNightFor(me: Person, id: Long): GameNight = nightFor(me, id).takeUnless { it.isOver(calendar.today()) } ?: notFound()

    private fun friends() = plays.peopleByLastPlay().filterIsInstance<Friend>()
}
