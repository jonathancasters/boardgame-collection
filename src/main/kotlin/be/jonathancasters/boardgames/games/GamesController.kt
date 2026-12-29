package be.jonathancasters.boardgames.games

import arrow.core.flatMap
import arrow.core.toEitherNel
import be.jonathancasters.boardgames.people.Person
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
import java.text.Collator
import java.util.Locale

@Controller
class GamesController(private val games: Games, private val labels: Labels) {

    @GetMapping("/")
    fun collection(
        @RequestParam(defaultValue = "") q: String,
        @RequestParam mechanic: Long?,
        @RequestParam weight: WeightBand?,
        @RequestParam players: Int?,
        @RequestParam tag: Set<Long>?,
        @RequestParam status: Status?,
        @ModelAttribute("me") me: Person,
        model: Model,
        locale: Locale,
    ): String {
        val filter = CollectionFilter(q, mechanic, weight, players, tag.orEmpty(), status.takeIf { me.isOwner })
        val all = games.all()
        val expansions = all.filter { it.isExpansion }.groupBy { it.baseGameId }
        val baseGames = all.filterNot { it.isExpansion }
        val found = baseGames.filter { filter.matches(it, expansions[it.id].orEmpty()) }
        val byName = compareBy(Collator.getInstance(locale)) { game: Game -> game.name }

        addLabels(model, locale)
        model.addAttribute("filter", filter)
        model.addAttribute("total", baseGames.count { it.isInCollection })
        model.addAttribute("games", views(found.sortedWith(byName), me, locale))
        return "games"
    }

    @GetMapping("/games/{id:\\d+}")
    fun game(@PathVariable id: Long, @ModelAttribute("me") me: Person, model: Model, locale: Locale, response: HttpServletResponse): Any {
        val game = games.find(id) ?: notFound()
        if (game.baseGameId != null) return goTo("/games/${game.baseGameId}#expansion-${game.id}")
        if (!me.isOwner && !game.isInCollection) {
            response.status = HttpStatus.GONE.value()
            return "game-sold"
        }
        val expansions = games.expansionsOf(id).filter { me.isOwner || it.isInCollection }
        model.addAttribute("game", views(listOf(game), me, locale).single())
        model.addAttribute("expansions", views(expansions, me, locale))
        return "game"
    }

    @GetMapping("/games/new")
    fun newGame(model: Model, locale: Locale): String = showForm(GameForm(), null, null, emptyList(), model, locale)

    @PostMapping("/games")
    fun addGame(form: GameForm, model: Model, locale: Locale, response: HttpServletResponse): Any =
        save(form, null, null, model, locale, response)

    @GetMapping("/games/{id}/expansions/new")
    fun newExpansion(@PathVariable id: Long, model: Model, locale: Locale): String =
        showForm(GameForm(), null, baseGame(id), emptyList(), model, locale)

    @PostMapping("/games/{id}/expansions")
    fun addExpansion(@PathVariable id: Long, form: GameForm, model: Model, locale: Locale, response: HttpServletResponse): Any =
        save(form, null, baseGame(id), model, locale, response)

    @GetMapping("/games/{id}/edit")
    fun editGame(@PathVariable id: Long, model: Model, locale: Locale): String {
        val game = games.find(id) ?: notFound()
        return showForm(formOf(game.details, locale), game, baseOf(game), emptyList(), model, locale)
    }

    @PostMapping("/games/{id}/edit")
    fun changeGame(@PathVariable id: Long, form: GameForm, model: Model, locale: Locale, response: HttpServletResponse): Any {
        val game = games.find(id) ?: notFound()
        return save(form, game, baseOf(game), model, locale, response)
    }

    @PostMapping("/games/{id}/status")
    fun changeStatus(
        @PathVariable id: Long,
        @RequestParam status: Status,
        @RequestParam(defaultValue = "false") withExpansions: Boolean,
    ): Any {
        val game = games.find(id) ?: notFound()
        games.setStatus(id, status, withExpansions && status == Status.SOLD)
        return goTo("/games/${game.id}")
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
        form.toDetails(isExpansion = base != null)
            .flatMap { details ->
                val saved = if (game == null) games.add(details, base?.id) else games.change(game.id, details)
                saved.onLeft { model.addAttribute("sameNumber", games.findByBggId(details.bggId)) }.toEitherNel()
            }
            .fold(
                { problems ->
                    response.status = HttpStatus.UNPROCESSABLE_CONTENT.value()
                    showForm(form, game, base, problems, model, locale)
                },
                { id -> goTo("/games/$id") },
            )

    private fun showForm(form: GameForm, game: Game?, base: Game?, problems: List<GameProblem>, model: Model, locale: Locale): String {
        addLabels(model, locale)
        model.addAttribute("form", form)
        model.addAttribute("game", game)
        model.addAttribute("base", base)
        model.addAttribute("problems", problems.associateBy { it.field })
        model.addAttribute("ownedExpansions", game?.let { games.expansionsOf(it.id).count(Game::isInCollection) } ?: 0)
        return "game-form"
    }

    private fun formOf(details: GameDetails, locale: Locale) = GameForm(
        name = details.name,
        mechanic = details.mechanicId?.toString().orEmpty(),
        minPlayers = details.players?.first?.toString().orEmpty(),
        maxPlayers = details.players?.last?.toString().orEmpty(),
        playtime = details.playtimeMinutes?.toString().orEmpty(),
        weight = details.weight?.let { numberText(it, locale) }.orEmpty(),
        bgg = details.bggId?.toString().orEmpty(),
        tags = details.tagIds,
    )

    private fun views(list: List<Game>, me: Person, locale: Locale): List<GameView> {
        val mechanics = labels.all(LabelKind.MECHANICS).associateBy { it.id }
        val tags = labels.all(LabelKind.TAGS).associateBy { it.id }
        return list.map { GameView(it, mechanics, tags, locale, forOwner = me.isOwner) }
    }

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
