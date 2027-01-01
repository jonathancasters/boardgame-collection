package be.jonathancasters.boardgames.games

import arrow.core.flatMap
import arrow.core.toEitherNel
import be.jonathancasters.boardgames.bgg.BggGame
import be.jonathancasters.boardgames.bgg.BoardGameGeek
import be.jonathancasters.boardgames.loans.Loans
import be.jonathancasters.boardgames.nights.GameNights
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.plays.OtherGames
import be.jonathancasters.boardgames.plays.PlayCalendar
import be.jonathancasters.boardgames.plays.isCalled
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.stopwatch.Stopwatch
import be.jonathancasters.boardgames.tips.Tips
import be.jonathancasters.boardgames.tour.Tour
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import be.jonathancasters.boardgames.wishes.Wishes
import jakarta.servlet.http.HttpServletResponse
import java.text.Collator
import java.time.LocalDate
import java.util.Locale
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam

@Controller
class GamesController(
    private val games: Games,
    private val labels: Labels,
    private val gameViews: GameViews,
    private val people: People,
    private val gamePage: GamePage,
    private val tour: Tour,
    private val wishes: Wishes,
    private val otherGames: OtherGames,
    private val loans: Loans,
    private val nights: GameNights,
    private val tips: Tips,
    private val stopwatch: Stopwatch,
    private val calendar: PlayCalendar,
    private val bgg: BoardGameGeek,
) {
    data class Borrowed(val game: Game, val since: LocalDate)

    @GetMapping("/")
    fun collection(
        @RequestParam(defaultValue = "") q: String,
        @RequestParam mechanic: Long?,
        @RequestParam complexity: ComplexityLevel?,
        @RequestParam players: Int?,
        @RequestParam tag: Set<Long>?,
        @RequestParam status: Status?,
        @RequestParam sort: SortOrder?,
        @ModelAttribute("me") me: Person,
        model: Model,
        locale: Locale,
    ): String {
        val filter = CollectionFilter(q, mechanic, complexity, players, tag.orEmpty(), status.takeIf { me.isOwner })
        val all = games.all()
        val expansions = all.filter { it.isExpansion }.groupBy { it.baseGameId }
        val baseGames = all.filterNot { it.isExpansion }
        val found = baseGames.filter { filter.matches(it, expansions[it.id].orEmpty()) }
        val views = gameViews.seenBy(me, locale)

        addLabels(model, locale)
        model.addAttribute("filter", filter)
        model.addAttribute("hasGames", baseGames.any { it.isVisibleTo(me) })
        model.addAttribute("total", baseGames.count { it.isInCollection })
        model.addAttribute("found", found.size)
        model.addAttribute("shelf", arrange(found.map(views::of), sort ?: SortOrder.COMPLEXITY, locale))
        model.addAttribute("sort", sort ?: SortOrder.COMPLEXITY)
        model.addAttribute("invitedToTour", me is Friend && tour.isOfferedTo(me))
        model.addAttribute("ownerName", people.owner().firstName)
        model.addAttribute("nights", nights.upcomingFor(me, calendar.today()).take(2))
        if (me.isOwner) {
            model.addAttribute("tips", tips.open())
            model.addAttribute("timed", stopwatch.view(games))
        }
        model.addAttribute("borrowed", loans.all().filter { it.isTo(me) }.mapNotNull { loan -> baseGames.find { it.id == loan.gameId }?.let { Borrowed(it, loan.since) } })
        return "games"
    }

    @GetMapping("/games/{id:\\d+}")
    fun game(@PathVariable id: Long, @RequestParam sort: SortOrder?, @ModelAttribute("me") me: Person, model: Model, locale: Locale, response: HttpServletResponse): Any {
        val game = games.find(id) ?: notFound()
        if (!game.isVisibleTo(me)) {
            response.status = HttpStatus.GONE.value()
            return "game-sold"
        }
        if (game.isExpansion) return goTo(game.address)
        return gamePage.show(game, me, sort, model, locale)
    }

    @GetMapping("/games/new")
    fun newGame(@RequestParam wish: Long?, @RequestParam playedElsewhere: Long?, @RequestParam search: String?, model: Model, locale: Locale): String {
        search(search, null, isExpansion = false, model)
        return showForm(formFor(wish, playedElsewhere), null, null, emptyList(), model, locale)
    }

    @PostMapping("/games", params = ["fill"])
    fun fillNewGame(@RequestParam fill: Int, form: GameForm, model: Model, locale: Locale): String =
        fill(form, fill, null, null, model, locale)

    @PostMapping("/games")
    fun addGame(form: GameForm, model: Model, locale: Locale, response: HttpServletResponse): Any =
        save(form, null, null, model, locale, response)

    @GetMapping("/games/{id}/expansions/new")
    fun newExpansion(@PathVariable id: Long, @RequestParam wish: Long?, @RequestParam search: String?, model: Model, locale: Locale): String {
        search(search, null, isExpansion = true, model)
        return showForm(formFor(wish, null), null, baseGame(id), emptyList(), model, locale)
    }

    @PostMapping("/games/{id}/expansions", params = ["fill"])
    fun fillNewExpansion(@PathVariable id: Long, @RequestParam fill: Int, form: GameForm, model: Model, locale: Locale): String =
        fill(form, fill, null, baseGame(id), model, locale)

    @PostMapping("/games/{id}/expansions")
    fun addExpansion(@PathVariable id: Long, form: GameForm, model: Model, locale: Locale, response: HttpServletResponse): Any =
        save(form, null, baseGame(id), model, locale, response)

    @GetMapping("/games/{id}/edit")
    fun editGame(@PathVariable id: Long, @RequestParam search: String?, model: Model, locale: Locale): String {
        val game = games.find(id) ?: notFound()
        search(search, game, game.isExpansion, model)
        return showForm(formOf(game.details, locale), game, baseOf(game), emptyList(), model, locale)
    }

    @PostMapping("/games/{id}/edit", params = ["fill"])
    fun fillGame(@PathVariable id: Long, @RequestParam fill: Int, form: GameForm, model: Model, locale: Locale): String {
        val game = games.find(id) ?: notFound()
        return fill(form, fill, game, baseOf(game), model, locale)
    }

    @PostMapping("/games/{id}/edit")
    fun changeGame(@PathVariable id: Long, form: GameForm, model: Model, locale: Locale, response: HttpServletResponse): Any {
        val game = games.find(id) ?: notFound()
        return save(form, game, baseOf(game), model, locale, response)
    }

    private fun search(typed: String?, game: Game?, isExpansion: Boolean, model: Model) {
        if (typed == null || !bgg.isOn) return
        val onShelf = games.all().filter { it.id != game?.id }.associateBy { it.details.bggId }
        bgg.search(typed, isExpansion).fold(
            { model.addAttribute("bggProblem", it) },
            { found -> model.addAttribute("found", found.map { Found(it, onShelf[it.id]) }) },
        )
    }

    /** The form comes along as it was typed, so choosing a game from the results loses nothing. */
    private fun fill(form: GameForm, number: Int, game: Game?, base: Game?, model: Model, locale: Locale): String {
        val chosen = if (bgg.isOn) bgg.find(number).onLeft { model.addAttribute("bggProblem", it) }.getOrNull() else null
        model.addAttribute("filledFrom", chosen)
        val filled = chosen?.let {
            val before = form.filledFrom?.let(bgg::find)?.getOrNull()
            (before?.let { form.without(it, locale) } ?: form).filledWith(chosen, locale)
        }
        return showForm(filled ?: form, game, base, emptyList(), model, locale)
    }

    data class Found(val game: BggGame, val onShelf: Game?)

    /** Every mechanic that is explained or used, with how many games on the shelf have it. */
    @GetMapping("/mechanics")
    fun mechanics(model: Model, locale: Locale): String {
        data class MechanicView(val id: Long, val name: String, val explanation: String?, val games: Int)
        val games = games.all().filter { it.isInCollection && !it.isExpansion }.flatMap { it.details.allMechanicIds }.groupingBy { it }.eachCount()
        val mechanics = labels.all(LabelKind.MECHANICS).map { MechanicView(it.id, it.name(locale), it.explanation?.of(locale), games[it.id] ?: 0) }
        model.addAttribute("mechanics", mechanics.filter { it.games > 0 || it.explanation != null }.sortedWith(compareBy(Collator.getInstance(locale)) { it.name }))
        return "mechanics"
    }

    @PostMapping("/games/{id}/status")
    fun changeStatus(
        @PathVariable id: Long,
        @RequestParam status: Status,
        @RequestParam(defaultValue = "false") withExpansions: Boolean,
    ): Any {
        val game = games.find(id) ?: notFound()
        games.setStatus(id, status, withExpansions && status == Status.SOLD)
        if (status == Status.SOLD) loans.end(id)
        return goTo(game.address)
    }

    @PostMapping("/games/{id}/delete")
    fun deleteGame(@PathVariable id: Long, model: Model, locale: Locale, response: HttpServletResponse): Any {
        val game = games.find(id) ?: notFound()
        return games.delete(id).fold(
            { problem ->
                response.status = HttpStatus.CONFLICT.value()
                showForm(formOf(game.details, locale), game, baseOf(game), listOf(problem), model, locale)
            },
            { goTo(if (game.baseGameId == null) "/" else "/games/${game.baseGameId}") },
        )
    }

    private fun save(form: GameForm, game: Game?, base: Game?, model: Model, locale: Locale, response: HttpServletResponse): Any =
        withoutDeletedLabels(form).toDetails(isExpansion = base != null)
            .flatMap { details ->
                val saved = if (game == null) games.add(details, base?.id, form.playedElsewhere) else games.change(game.id, details)
                saved.onLeft { model.addAttribute("sameNumber", games.findByBggId(details.bggId)) }.toEitherNel()
            }
            .fold(
                { problems ->
                    response.status = HttpStatus.UNPROCESSABLE_CONTENT.value()
                    showForm(form, game, base, problems, model, locale)
                },
                { id ->
                    form.wish?.let(wishes::remove)
                    goTo("/games/$id")
                },
            )

    private fun withoutDeletedLabels(form: GameForm) = form.copy(
        mechanic = form.mechanic.takeIf { chosen -> labels.all(LabelKind.MECHANICS).any { "${it.id}" == chosen } }.orEmpty(),
        extraMechanics = form.extraMechanics intersect labels.all(LabelKind.MECHANICS).map { it.id }.toSet(),
        tags = form.tags intersect labels.all(LabelKind.TAGS).map { it.id }.toSet(),
    )

    private fun showForm(form: GameForm, game: Game?, base: Game?, problems: List<GameProblem>, model: Model, locale: Locale): String {
        addLabels(model, locale)
        model.addAttribute("form", form)
        model.addAttribute("game", game)
        model.addAttribute("base", base)
        model.addAttribute("problems", problems.associateBy { it.field })
        model.addAttribute("canLookUp", bgg.isOn)
        model.addAttribute("lookupPath", if (game != null) "/games/${game.id}/edit" else if (base != null) "/games/${base.id}/expansions/new" else "/games/new")
        model.addAttribute("ownedExpansions", game?.let { games.expansionsOf(it.id).count(Game::isInCollection) } ?: 0)
        return "game-form"
    }

    /** What is known about a wish or a game of someone else does not have to be typed again. */
    private fun formFor(wish: Long?, playedElsewhere: Long?): GameForm {
        val wanted = wish?.let(wishes::find)
        val played = playedElsewhere?.let(otherGames::find)
        val name = wanted?.details?.name ?: played?.name ?: return GameForm()
        val bggId = wanted?.details?.bggId ?: played?.bggId
        return GameForm(
            name = name,
            bgg = bggId?.toString().orEmpty(),
            wish = (wanted ?: wishes.all().find { isSame(it.details.name, it.details.bggId, name, bggId) })?.id,
            playedElsewhere = (played ?: otherGames.all().find { it.isCalled(name, bggId) })?.id,
        )
    }

    private fun formOf(details: GameDetails, locale: Locale) = GameForm(
        name = details.name,
        mechanic = details.mechanicId?.toString().orEmpty(),
        extraMechanics = details.extraMechanicIds,
        minPlayers = details.players?.first?.toString().orEmpty(),
        maxPlayers = details.players?.last?.toString().orEmpty(),
        minPlaytime = details.playtime?.first?.toString().orEmpty(),
        maxPlaytime = details.playtime?.takeIf { it.first != it.last }?.last?.toString().orEmpty(),
        complexity = details.complexity?.let { numberText(it, locale) }.orEmpty(),
        bgg = details.bggId?.toString().orEmpty(),
        tags = details.tagIds,
        description = details.description.orEmpty(),
    )

    private fun addLabels(model: Model, locale: Locale) {
        data class Choice(val id: Long, val name: String)
        fun choices(kind: LabelKind) = labels.all(kind).map { Choice(it.id, it.name(locale)) }
            .sortedWith(compareBy(Collator.getInstance(locale)) { it.name })
        model.addAttribute("mechanics", choices(LabelKind.MECHANICS))
        model.addAttribute("tags", choices(LabelKind.TAGS))
    }

    private fun baseOf(game: Game): Game? = game.baseGameId?.let(games::find)

    private fun baseGame(id: Long): Game = games.find(id)?.takeUnless { it.isExpansion } ?: notFound()
}
