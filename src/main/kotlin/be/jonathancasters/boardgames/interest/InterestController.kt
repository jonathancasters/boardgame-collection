package be.jonathancasters.boardgames.interest

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping

@Controller
class InterestController(private val interests: Interests, private val games: Games) {

    @PostMapping("/games/{id}/interest")
    fun show(@PathVariable id: Long, @ModelAttribute("me") me: Person): Any {
        interests.show(me, gameOnShelf(id).id)
        return goTo("/games/$id")
    }

    @PostMapping("/games/{id}/interest/remove")
    fun withdraw(@PathVariable id: Long, @ModelAttribute("me") me: Person): Any {
        interests.withdraw(me, gameOnShelf(id).id)
        return goTo("/games/$id")
    }

    private fun gameOnShelf(id: Long): Game = games.find(id)?.takeIf { it.isInCollection && !it.isExpansion } ?: notFound()
}
