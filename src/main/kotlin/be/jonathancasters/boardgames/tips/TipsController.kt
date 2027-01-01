package be.jonathancasters.boardgames.tips

import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.People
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
import org.springframework.web.bind.annotation.RequestMapping

/** Friends write tips here. The owner finds them on the want list. */
@Controller
@RequestMapping("/tips")
class TipsController(private val tips: Tips, private val games: Games, private val people: People) {

    @GetMapping
    fun show(@ModelAttribute("me") me: Person, model: Model): Any =
        if (me is Friend) showForm(me, TipForm(), null, model) else goTo("/wishes#tips")

    @PostMapping
    fun tell(form: TipForm, @ModelAttribute("me") me: Person, model: Model, response: HttpServletResponse): Any {
        val friend = me as? Friend ?: notFound()
        return form.toDetails(games.all().filter { it.isInCollection }, tips.of(friend)).fold(
            { problem ->
                response.status = HttpStatus.UNPROCESSABLE_CONTENT.value()
                showForm(friend, form, problem, model)
            },
            { details ->
                tips.add(friend, details)
                goTo("/tips?saved")
            },
        )
    }

    @PostMapping("/{id}/withdraw")
    fun withdraw(@PathVariable id: Long, @ModelAttribute("me") me: Person): Any {
        tips.withdraw(me as? Friend ?: notFound(), id)
        return goTo("/tips")
    }

    @PostMapping("/{id}/take")
    fun take(@PathVariable id: Long): Any {
        tips.take(id)
        return goTo("/wishes")
    }

    @PostMapping("/{id}/dismiss")
    fun dismiss(@PathVariable id: Long): Any {
        tips.dismiss(id)
        return goTo("/wishes")
    }

    private fun showForm(friend: Friend, form: TipForm, problem: TipProblem?, model: Model): String {
        model.addAttribute("form", form)
        model.addAttribute("problem", problem)
        model.addAttribute("tips", tips.of(friend))
        model.addAttribute("ownerName", people.owner().firstName)
        return "tips"
    }
}
