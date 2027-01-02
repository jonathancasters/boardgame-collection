package be.jonathancasters.boardgames.games

import be.jonathancasters.boardgames.HomeCalendar
import be.jonathancasters.boardgames.loans.Loans
import be.jonathancasters.boardgames.nights.GameNights
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.stopwatch.Stopwatch
import be.jonathancasters.boardgames.tips.Tips
import be.jonathancasters.boardgames.tour.Tour
import java.time.LocalDate
import java.util.Locale
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.RequestParam

/** The shelf, with what is going on around it. */
@Controller
class ShelfController(
    private val games: Games,
    private val labels: Labels,
    private val gameViews: GameViews,
    private val tour: Tour,
    private val loans: Loans,
    private val nights: GameNights,
    private val tips: Tips,
    private val stopwatch: Stopwatch,
    private val calendar: HomeCalendar,
) {
    data class Borrowed(val game: Game, val since: LocalDate)

    @GetMapping("/")
    fun collection(
        @RequestParam(defaultValue = "") q: String,
        @RequestParam mechanic: Long?,
        @RequestParam complexity: ComplexityLevel?,
        @RequestParam players: Int?,
        @RequestParam minutes: Int?,
        @RequestParam box: BoxLanguage?,
        @RequestParam tag: Set<Long>?,
        @RequestParam status: Status?,
        @RequestParam sort: SortOrder?,
        @ModelAttribute("me") me: Person,
        model: Model,
        locale: Locale,
    ): String {
        val filter = CollectionFilter(q, mechanic, complexity, players, tag.orEmpty(), status.takeIf { me.isOwner }, minutes, box)
        val all = games.all()
        val expansions = all.filter { it.isExpansion }.groupBy { it.baseGameId }
        val baseGames = all.filterNot { it.isExpansion }
        val found = baseGames.filter { filter.matches(it, expansions[it.id].orEmpty()) }
        val views = gameViews.seenBy(me, locale)

        labels.addChoices(model, locale)
        model.addAttribute("filter", filter)
        model.addAttribute("hasGames", baseGames.any { it.isVisibleTo(me) })
        model.addAttribute("boxLanguages", (baseGames.filter { it.isInCollection }.flatMap { it.details.languages } + listOfNotNull(box)).distinct().sorted())
        model.addAttribute("total", baseGames.count { it.isInCollection })
        model.addAttribute("found", found.size)
        model.addAttribute("shelf", arrange(found.map(views::of), sort ?: SortOrder.COMPLEXITY, locale))
        model.addAttribute("sort", sort ?: SortOrder.COMPLEXITY)
        model.addAttribute("invitedToTour", me is Friend && tour.isOfferedTo(me))
        model.addAttribute("nights", nights.upcomingFor(me, calendar.today()).take(2))
        if (me.isOwner) {
            model.addAttribute("tips", tips.open())
            model.addAttribute("timed", stopwatch.view(games))
        }
        model.addAttribute("borrowed", loans.all().filter { it.isTo(me) }.mapNotNull { loan -> baseGames.find { it.id == loan.gameId }?.let { Borrowed(it, loan.since) } })
        return "games"
    }
}
