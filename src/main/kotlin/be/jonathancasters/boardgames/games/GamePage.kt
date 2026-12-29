package be.jonathancasters.boardgames.games

import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.Play
import be.jonathancasters.boardgames.plays.PlayCalendar
import be.jonathancasters.boardgames.plays.Plays
import org.springframework.stereotype.Component
import org.springframework.ui.Model
import java.time.LocalDate
import java.util.Locale

/** Fills the page of a base game. Its forms show the same page again when something needs a correction. */
@Component
class GamePage(
    private val games: Games,
    private val gameViews: GameViews,
    private val people: People,
    private val plays: Plays,
    private val calendar: PlayCalendar,
) {
    data class PlayView(val id: Long, val date: LocalDate, val times: Int, val expansions: List<String>, val players: List<String>)

    fun show(game: Game, me: Person, model: Model, locale: Locale): String {
        val views = gameViews.seenBy(me, locale)
        val expansions = games.expansionsOf(game.id)
        model.addAttribute("game", views.of(game))
        model.addAttribute("expansions", expansions.filter { it.isVisibleTo(me) }.map(views::of))
        model.addAttribute("ownerName", people.owner().name)
        if (me is Owner) {
            val everyone = people.all()
            model.addAttribute("plays", plays.of(game.id).map { view(it, expansions, everyone) })
            model.addAttribute("countingStarts", calendar.start.takeUnless { calendar.hasStarted() })
        }
        return "game"
    }

    private fun view(play: Play, expansions: List<Game>, everyone: List<Person>) = PlayView(
        id = play.id,
        date = play.details.date,
        times = play.details.times,
        expansions = expansions.filter { it.id in play.details.expansionIds }.map { it.name },
        players = everyone.filter { it.id in play.details.playerIds }.map { it.name },
    )
}
