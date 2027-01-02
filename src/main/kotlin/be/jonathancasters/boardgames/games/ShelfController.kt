package be.jonathancasters.boardgames.games

import be.jonathancasters.boardgames.HomeCalendar
import be.jonathancasters.boardgames.bgg.BggOpinions
import be.jonathancasters.boardgames.bgg.TermKind
import be.jonathancasters.boardgames.loans.Loans
import be.jonathancasters.boardgames.nights.GameNights
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.stopwatch.Stopwatch
import be.jonathancasters.boardgames.tips.Tips
import be.jonathancasters.boardgames.tour.Tour
import be.jonathancasters.boardgames.web.shelfView
import jakarta.servlet.http.HttpServletRequest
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
    private val bggOpinions: BggOpinions,
) {
    data class Borrowed(val game: Game, val since: LocalDate)

    @GetMapping("/")
    fun collection(
        @RequestParam(defaultValue = "") q: String,
        @RequestParam category: String?,
        @RequestParam mechanism: String?,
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
        request: HttpServletRequest,
    ): String {
        val filter = CollectionFilter(q, category?.ifEmpty { null }, mechanism?.ifEmpty { null }, complexity, players, tag.orEmpty(), status.takeIf { me.isOwner }, minutes, box)
        val all = games.all()
        val expansions = all.filter { it.isExpansion }.groupBy { it.baseGameId }
        val baseGames = all.filterNot { it.isExpansion }
        val found = baseGames.filter { filter.matches(it, expansions[it.id].orEmpty()) }
        val views = gameViews.seenBy(me, locale)

        val onShelf = baseGames.filter { it.isOnShelf }
        model.addAttribute("tags", labels.choices(locale))
        val (categories, mechanisms) = onShelf.flatMap { it.kinds.categories }.toSet() to onShelf.flatMap { it.kinds.mechanisms }.toSet()
        // What is chosen stays in the list, also when its last game is gone
        model.addAttribute("categories", (categories + setOfNotNull(filter.category)).sorted())
        model.addAttribute("mechanisms", (mechanisms + setOfNotNull(filter.mechanism)).sorted())
        val terms = listOf(TermKind.CATEGORY to filter.category.takeIf { it in categories }, TermKind.MECHANISM to filter.mechanism.takeIf { it in mechanisms })
        model.addAttribute("terms", terms.mapNotNull { (kind, name) -> name?.let { bggOpinions.term(kind, it) } })
        model.addAttribute("filter", filter)
        model.addAttribute("hasGames", baseGames.any { it.isVisibleTo(me) })
        model.addAttribute("boxLanguages", (baseGames.filter { it.isInCollection }.flatMap { it.details.languages } + listOfNotNull(box)).distinct().sorted())
        model.addAttribute("total", baseGames.count { it.isInCollection })
        model.addAttribute("found", found.size)
        model.addAttribute("shelf", arrange(found.map(views::of), sort ?: SortOrder.COMPLEXITY, locale))
        model.addAttribute("sort", sort ?: SortOrder.COMPLEXITY)
        model.addAttribute("view", request.shelfView())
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
