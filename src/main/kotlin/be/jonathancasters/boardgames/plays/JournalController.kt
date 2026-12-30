package be.jonathancasters.boardgames.plays

import be.jonathancasters.boardgames.forSearch
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.ratings.Opinion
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
        val scores = ratings.perGame().mapNotNull { (game, ofGame) -> ofGame.owner?.let { game to it.score } }.toMap()
        model.addAttribute("journal", Journal(year ?: calendar.today().year, me, games.all(), others.all(), plays.all(), scores))
        model.addAttribute("names", people.all().associate { it.id to it.firstName })
        model.addAttribute("wished", wishes.all().map { it.details.name.forSearch() }.toSet())
        model.addAttribute("countingStarts", calendar.start.takeUnless { calendar.hasStarted() })
        return "journal"
    }

    @PostMapping("/{id}/score")
    fun score(@PathVariable id: Long, @RequestParam score: Int, @RequestParam year: Int, @ModelAttribute("me") me: Owner): Any {
        val game = others.find(id) ?: notFound()
        if (score in 1..10) ratings.rate(game.id, me, Opinion(score, null))
        return goTo("/journal?year=$year#game-$id")
    }
}
