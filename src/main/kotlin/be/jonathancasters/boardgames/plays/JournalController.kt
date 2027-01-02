package be.jonathancasters.boardgames.plays

import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.games.OtherGames
import be.jonathancasters.boardgames.games.isSame
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.people.clearNames
import be.jonathancasters.boardgames.ratings.RatingForm
import be.jonathancasters.boardgames.ratings.Ratings
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import be.jonathancasters.boardgames.wishes.Wishes
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam

@Controller
@RequestMapping("/journal")
class JournalController(
    private val plays: Plays,
    private val games: Games,
    private val others: OtherGames,
    private val ratings: Ratings,
    private val wishes: Wishes,
    private val people: People,
    private val calendar: PlayCalendar,
) {
    @GetMapping
    fun show(@RequestParam year: Int?, @ModelAttribute("me") me: Owner, model: Model): String {
        val thisYear = maxOf(calendar.today(), calendar.start).year
        val scores = ratings.perGame().mapNotNull { (game, ofGame) -> ofGame.owner?.let { game to it.score } }.toMap()
        val journal = Journal(year?.takeIf { it in calendar.start.year..thisYear } ?: thisYear, me, games.all(), others.all(), plays.all(), scores)
        val wished = wishes.all().map { it.details }
        model.addAttribute("journal", journal)
        model.addAttribute("names", clearNames(people.all()))
        model.addAttribute("wished", journal.entries.filter { game -> wished.any { isSame(it.name, it.bggId, game.name, game.bggId) } }.map { it.id }.toSet())
        model.addAttribute("countingStarts", calendar.start.takeUnless { calendar.hasStarted() })
        return "journal"
    }

    @PostMapping("/{id}/score")
    fun score(@PathVariable id: Long, form: RatingForm, @RequestParam year: Int, @ModelAttribute("me") me: Owner): Any {
        val game = others.find(id) ?: notFound()
        val problem = form.toOpinion().onRight { ratings.rate(game.id, me, it) }.isLeft()
        return goTo("/journal?year=$year${if (problem) "&unscored=$id" else ""}#game-$id")
    }
}
