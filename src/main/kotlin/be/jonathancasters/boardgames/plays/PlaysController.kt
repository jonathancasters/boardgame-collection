package be.jonathancasters.boardgames.plays

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping

@Controller
class PlaysController(private val plays: Plays, private val games: Games, private val calendar: PlayCalendar) {

    @PostMapping("/games/{id}/plays/today")
    fun playedToday(@PathVariable id: Long): Any {
        val game = baseGame(id)
        return calendar.check(calendar.today()).fold(
            { goTo(game.address) },
            { today -> goTo("${game.address}?logged=${plays.addUnlessJustAdded(id, PlayDetails(today))}#plays") },
        )
    }

    @GetMapping("/games/{id}/plays/new")
    fun newPlay(@PathVariable id: Long, model: Model): String =
        showForm(PlayForm(PlayDetails(calendar.today())), baseGame(id), null, null, model)

    @PostMapping("/games/{id}/plays")
    fun add(@PathVariable id: Long, form: PlayForm, model: Model, response: HttpServletResponse): Any {
        val game = baseGame(id)
        return save(form, game, null, model, response) { plays.add(id, it) }
    }

    @GetMapping("/plays/{id}")
    fun play(@PathVariable id: Long, model: Model): String {
        val play = plays.find(id) ?: notFound()
        return showForm(PlayForm(play.details), baseGame(play.gameId), play, null, model)
    }

    @PostMapping("/plays/{id}")
    fun change(@PathVariable id: Long, form: PlayForm, model: Model, response: HttpServletResponse): Any {
        val play = plays.find(id) ?: notFound()
        return save(form, baseGame(play.gameId), play, model, response) { plays.change(play, it) }
    }

    @PostMapping("/plays/{id}/delete")
    fun delete(@PathVariable id: Long): Any {
        val play = plays.find(id) ?: notFound()
        plays.delete(id)
        return goTo("/games/${play.gameId}#plays")
    }

    private fun save(form: PlayForm, game: Game, play: Play?, model: Model, response: HttpServletResponse, save: (PlayDetails) -> Unit): Any =
        form.toDetails(calendar).fold(
            { problem ->
                response.status = HttpStatus.UNPROCESSABLE_CONTENT.value()
                showForm(form, game, play, problem, model)
            },
            { details ->
                save(details)
                goTo("${game.address}#plays")
            },
        )

    private fun showForm(form: PlayForm, game: Game, play: Play?, problem: PlayProblem?, model: Model): String {
        model.addAttribute("form", form)
        model.addAttribute("game", game)
        model.addAttribute("play", play)
        model.addAttribute("problem", problem)
        model.addAttribute("expansions", games.expansionsOf(game.id).filter { it.isInCollection || it.id in form.expansions })
        model.addAttribute("people", plays.peopleByLastPlay())
        model.addAttribute("start", calendar.start)
        model.addAttribute("today", calendar.today())
        return "play-form"
    }

    private fun baseGame(id: Long): Game = games.find(id)?.takeUnless { it.isExpansion } ?: notFound()
}
