package be.jonathancasters.boardgames.games

import be.jonathancasters.boardgames.interest.Interests
import be.jonathancasters.boardgames.loans.LoanForm
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.people.clearNames
import be.jonathancasters.boardgames.plays.Play
import be.jonathancasters.boardgames.plays.PlayCalendar
import be.jonathancasters.boardgames.plays.PlayDetails
import be.jonathancasters.boardgames.plays.PlayForm
import be.jonathancasters.boardgames.plays.Plays
import be.jonathancasters.boardgames.plays.Playtimes
import be.jonathancasters.boardgames.plays.Winners
import be.jonathancasters.boardgames.stopwatch.Stopwatch
import org.springframework.stereotype.Component
import org.springframework.ui.Model
import java.time.LocalDate
import java.util.Locale

/** Fills the page of a base game. Its forms show the same page again when something needs a correction. */
@Component
class GamePage(
    private val games: Games,
    private val gameViews: GameViews,
    private val plays: Plays,
    private val calendar: PlayCalendar,
    private val interests: Interests,
    private val stopwatch: Stopwatch,
) {
    data class PlayView(val play: Play, val expansions: List<String>, val players: List<String>)

    data class PhotoView(val address: String, val date: LocalDate)

    fun show(game: Game, me: Person, sort: SortOrder?, model: Model, locale: Locale): String {
        val views = gameViews.seenBy(me, locale)
        val expansions = games.expansionsOf(game.id)
        model.addAttribute("game", views.of(game))
        val order = sort?.takeIf { it in EXPANSION_ORDERS } ?: EXPANSION_ORDERS.first()
        model.addAttribute("sort", order)
        model.addAttribute("sortOrders", EXPANSION_ORDERS)
        model.addAttribute("expansions", arrange(expansions.filter { it.isVisibleTo(me) }.map(views::of), order, locale).flatMap { it.games })
        val played = plays.of(game.id)
        model.addAttribute("photos", played.mapNotNull { play -> play.photoAddress?.let { PhotoView(it, play.details.date) } })
        model.addAttribute("joined", played.filter { it.includes(me) }.sumOf { it.details.times })
        model.addAttribute("averages", Playtimes(played).averages(game.id))
        val everyone = plays.peopleByLastPlay()
        model.addAttribute("names", clearNames(everyone))
        val winners = Winners(played, plays.lowestWins(game.id) == true)
        model.addAttribute("winners", winners)
        model.addAttribute("bestScoreWith", expansions.filter { it.isVisibleTo(me) && it.id in winners.best?.expansionIds.orEmpty() }.map { it.name })
        model.addAttribute("finishedWithMe", played.filter { me !is Owner && it.result != null && it.includes(me) })
        val interested = interests.perGame()[game.id].orEmpty()
        model.addAttribute("wantsToPlay", interested.any { it.id == me.id })
        if (me is Owner) {
            model.addAttribute("interested", interested.map { it.name })
            model.addAttribute("plays", played.map { view(it, expansions, everyone) })
            model.addAttribute("countingStarts", calendar.start.takeUnless { calendar.hasStarted() })
            model.addAttribute("canTime", game.isInCollection && calendar.hasStarted() && stopwatch.now() == null)
            model.addAttribute("timed", stopwatch.view(games))
            model.addAttribute("playForm", PlayForm(PlayDetails(calendar.today(), playerIds = setOf(me.id))))
            model.addAttribute("people", everyone)
            model.addAttribute("loanForm", LoanForm(date = calendar.today().toString()))
            model.addAttribute("borrowers", everyone.filterIsInstance<Friend>())
            model.addAttribute("start", calendar.start)
            model.addAttribute("today", calendar.today())
        }
        return "game"
    }

    private fun view(play: Play, expansions: List<Game>, everyone: List<Person>) = PlayView(
        play = play,
        expansions = expansions.filter { it.id in play.details.expansionIds }.map { it.name },
        players = everyone.filter { it.id in play.details.playerIds }.map { it.name },
    )
}
