package be.jonathancasters.boardgames.games

import arrow.core.flatMap
import arrow.core.toEitherNel
import be.jonathancasters.boardgames.bgg.BggGame
import be.jonathancasters.boardgames.bgg.BoardGameGeek
import be.jonathancasters.boardgames.cleanLine
import be.jonathancasters.boardgames.loans.Loans
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.web.askForCorrection
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import be.jonathancasters.boardgames.wishes.Wishes
import jakarta.servlet.http.HttpServletResponse
import java.util.Locale
import org.springframework.context.MessageSource
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.util.UriComponentsBuilder

@Controller
class GamesController(
    private val games: Games,
    private val labels: Labels,
    private val gamePage: GamePage,
    private val wishes: Wishes,
    private val otherGames: OtherGames,
    private val loans: Loans,
    private val bgg: BoardGameGeek,
    private val texts: MessageSource,
) {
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
        return showForm(GameForm(game.details, locale), game, baseOf(game), emptyList(), model, locale)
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
                showForm(GameForm(game.details, locale), game, baseOf(game), listOf(problem), model, locale)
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
                    response.askForCorrection()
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
        labels.addChoices(model, locale)
        model.addAttribute("form", form)
        model.addAttribute("game", game)
        model.addAttribute("base", base)
        model.addAttribute("problems", problems.associateBy { it.field })
        model.addAttribute("canLookUp", bgg.isOn)
        model.addAttribute("lookupPath", if (game != null) "/games/${game.id}/edit" else if (base != null) "/games/${base.id}/expansions/new" else "/games/new")
        model.addAttribute("videoSearch", form.name.cleanLine().ifEmpty { null }?.let { videosFor(it, locale) })
        model.addAttribute("ownedExpansions", game?.let { games.expansionsOf(it.id).count(Game::isInCollection) } ?: 0)
        return "game-form"
    }

    private fun videosFor(name: String, locale: Locale): String =
        UriComponentsBuilder.fromUriString("https://www.youtube.com/results").queryParam("search_query", "{words}").encode()
            .buildAndExpand(texts.getMessage("form.video.words", arrayOf(name), locale)).toUriString()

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

    private fun baseOf(game: Game): Game? = game.baseGameId?.let(games::find)

    private fun baseGame(id: Long): Game = games.find(id)?.takeUnless { it.isExpansion } ?: notFound()
}
