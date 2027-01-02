package be.jonathancasters.boardgames.plays

import arrow.core.getOrElse
import be.jonathancasters.boardgames.people.clearNames
import be.jonathancasters.boardgames.web.askForCorrection
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import jakarta.servlet.http.HttpServletResponse
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam

/** Who won a play. This comes after logging it, because only then the app knows who played. */
@Controller
@RequestMapping("/plays/{id}/result")
class ResultController(private val plays: Plays, private val playedGames: PlayedGames) {

    @GetMapping
    fun ask(@PathVariable id: Long, @RequestParam together: Boolean?, @RequestParam(defaultValue = "false") logged: Boolean, model: Model): String {
        val play = find(id)
        val others = if (play.result == null && play.others == 0) othersBefore(play) else play.others
        return show(play, ResultForm.of(play, together ?: wasTogether(play), plays.lowestWins(play.gameId), others), logged, null, model)
    }

    @PostMapping
    fun save(@PathVariable id: Long, form: ResultForm, @RequestParam(defaultValue = "false") logged: Boolean, model: Model, response: HttpServletResponse): Any {
        val play = find(id)
        return form.toEnded(play, plays.lowestWins(play.gameId)).map { ended ->
            plays.finish(play, ended)
            goTo(gameOf(play).addressOfPlays(play.details, finished = id.takeIf { ended.result != null }))
        }.getOrElse { problem ->
            response.askForCorrection()
            show(play, form, logged, problem, model)
        }
    }

    private fun show(play: Play, form: ResultForm, logged: Boolean, problem: ResultProblem?, model: Model): String {
        val players = plays.peopleByLastPlay()
        model.addAttribute("play", play)
        model.addAttribute("game", gameOf(play))
        model.addAttribute("form", form)
        model.addAttribute("logged", logged)
        model.addAttribute("problem", problem)
        model.addAttribute("players", players.filter { it.id in play.details.playerIds })
        model.addAttribute("names", clearNames(players))
        model.addAttribute("isAlone", play.tableSize == 1)
        val before = (lastResult(play) as? Competed)?.standings.orEmpty().values
        model.addAttribute("withPoints", form.hasPoints || before.any { it.points != null })
        model.addAttribute("withPlaces", problem == ResultProblem.PLACE_INVALID || form.hasPlaces && !form.hasPoints || (before + (play.result as? Competed)?.standings.orEmpty().values).any { it.isGiven && it.place != 1 })
        return "play-result"
    }

    /** What to ask first. The label of a game says only so much, so the last time goes before it. */
    private fun wasTogether(play: Play): Boolean {
        return play.result?.let { it is Together } ?: (play.tableSize == 1 || lastResult(play)?.let { it is Together } ?: plays.isCooperative(play.gameId))
    }

    private fun lastResult(play: Play): PlayResult? = plays.of(play.gameId).firstOrNull { it.id != play.id && it.result != null && it.tableSize > 1 }?.result

    /** In a next round, the same people are still there. */
    private fun othersBefore(play: Play): Int =
        plays.of(play.gameId).firstOrNull { it.id != play.id && it.details.date == play.details.date && it.details.playerIds == play.details.playerIds }?.others ?: 0

    private fun find(id: Long): Play = plays.find(id)?.takeIf { it.details.canHaveResult } ?: notFound()

    private fun gameOf(play: Play): PlayedGame = playedGames.find(play.gameId) ?: notFound()
}
