package be.jonathancasters.boardgames.ratings

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.GamePage
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.games.SortOrder
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import java.util.Locale

@Controller
class RatingsController(private val games: Games, private val ratings: Ratings, private val page: GamePage) {

    @PostMapping("/games/{id}/rating")
    fun rate(
        @PathVariable id: Long,
        form: RatingForm,
        @RequestParam sort: SortOrder?,
        @ModelAttribute("me") me: Person,
        model: Model,
        locale: Locale,
        response: HttpServletResponse,
    ): Any {
        val game = visibleGame(id, me)
        return form.toOpinion().fold(
            { problem ->
                response.status = HttpStatus.UNPROCESSABLE_CONTENT.value()
                model.addAttribute("ratingProblem", problem)
                model.addAttribute("ratedGame", game.id)
                model.addAttribute("typedRating", form)
                page.show(baseOf(game), me, sort, model, locale)
            },
            { opinion ->
                ratings.rate(id, me, if (game.isExpansion) opinion.copy(felt = null) else opinion)
                goTo(addressOf(game, "saved=$id", sort?.let { "sort=$it" }))
            },
        )
    }

    @PostMapping("/games/{id}/rating/remove")
    fun remove(@PathVariable id: Long, @RequestParam sort: SortOrder?, @ModelAttribute("me") me: Person): Any {
        val game = visibleGame(id, me)
        ratings.remove(id, me)
        return goTo(addressOf(game, sort?.let { "sort=$it" }))
    }

    /** The expansions keep the order they had. */
    private fun addressOf(game: Game, vararg parameters: String?): String {
        val query = parameters.filterNotNull().joinToString("&").let { if (it.isEmpty()) "" else "?$it" }
        return "/games/${baseOf(game).id}$query" + if (game.isExpansion) "#expansion-${game.id}" else ""
    }

    private fun visibleGame(id: Long, me: Person): Game =
        games.find(id)?.takeIf { it.isVisibleTo(me) && baseOf(it).isVisibleTo(me) } ?: notFound()

    private fun baseOf(game: Game): Game = game.baseGameId?.let(games::find) ?: game
}
