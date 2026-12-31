package be.jonathancasters.boardgames.loans

import arrow.core.getOrElse
import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.plays.PlayCalendar
import be.jonathancasters.boardgames.plays.Plays
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam

@Controller
class LoansController(private val loans: Loans, private val games: Games, private val plays: Plays, private val calendar: PlayCalendar) {
    data class LentGame(val game: Game, val loan: Loan)

    @GetMapping("/loans")
    fun list(model: Model): String {
        val all = games.all().associateBy { it.id }
        model.addAttribute("lent", loans.all().map { LentGame(all.getValue(it.gameId), it) })
        return "loans"
    }

    @GetMapping("/games/{id}/loan")
    fun ask(@PathVariable id: Long, model: Model): String =
        showForm(gameToLend(id), loans.all().find { it.gameId == id }?.let(::LoanForm) ?: LoanForm(date = calendar.today().toString()), null, model)

    @PostMapping("/games/{id}/loan")
    fun lend(@PathVariable id: Long, form: LoanForm, model: Model, response: HttpServletResponse): Any {
        val game = gameToLend(id)
        return form.toLoan(id, friends(), calendar.today()).map {
            loans.start(it)
            goTo("/games/$id") as Any
        }.getOrElse { problem ->
            response.status = HttpStatus.UNPROCESSABLE_CONTENT.value()
            showForm(game, form, problem, model)
        }
    }

    @PostMapping("/games/{id}/loan/end")
    fun takeBack(@PathVariable id: Long, @RequestParam(defaultValue = "false") toList: Boolean): Any {
        loans.end((games.find(id) ?: notFound()).id)
        return goTo(if (toList) "/loans" else "/games/$id")
    }

    private fun showForm(game: Game, form: LoanForm, problem: LoanProblem?, model: Model): String {
        model.addAttribute("game", game)
        model.addAttribute("loanForm", form)
        model.addAttribute("problem", problem)
        model.addAttribute("borrowers", friends())
        model.addAttribute("today", calendar.today())
        return "loan-form"
    }

    private fun friends() = plays.peopleByLastPlay().filterIsInstance<Friend>()

    private fun gameToLend(id: Long): Game = games.find(id)?.takeIf { it.isInCollection && !it.isExpansion } ?: notFound()
}
