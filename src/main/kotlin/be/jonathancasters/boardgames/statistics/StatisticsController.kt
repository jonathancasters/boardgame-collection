package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.games.LabelKind
import be.jonathancasters.boardgames.games.Labels
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.plays.PlayCalendar
import be.jonathancasters.boardgames.plays.Plays
import be.jonathancasters.boardgames.ratings.Ratings
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import java.util.Locale

@Controller
class StatisticsController(
    private val games: Games,
    private val plays: Plays,
    private val ratings: Ratings,
    private val people: People,
    private val labels: Labels,
    private val calendar: PlayCalendar,
) {
    @GetMapping("/statistics")
    fun show(model: Model, locale: Locale): String {
        val statistics = Statistics(games.all(), plays.all(), ratings.perGame(), people.all(), calendar.today())
        model.addAttribute("statistics", statistics)
        model.addAttribute("map", statistics.tasteMap?.let(::MapDrawing))
        model.addAttribute("mechanicNames", labels.all(LabelKind.MECHANICS).associate { it.id to it.name(locale) })
        model.addAttribute("ownerName", people.owner().firstName)
        return "statistics"
    }
}
