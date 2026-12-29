package be.jonathancasters.boardgames.games

import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.ratings.Ratings
import org.springframework.stereotype.Component
import org.springframework.ui.Model
import java.util.Locale

/** Fills the page of a base game. Its forms show the same page again when something needs a correction. */
@Component
class GamePage(private val games: Games, private val labels: Labels, private val ratings: Ratings, private val people: People) {

    fun show(game: Game, me: Person, model: Model, locale: Locale): String {
        val views = GameViews(labels, ratings, me, locale)
        model.addAttribute("game", views.of(game))
        model.addAttribute("expansions", games.expansionsOf(game.id).filter { it.isVisibleTo(me) }.map(views::of))
        model.addAttribute("ownerName", people.owner().name)
        return "game"
    }
}
