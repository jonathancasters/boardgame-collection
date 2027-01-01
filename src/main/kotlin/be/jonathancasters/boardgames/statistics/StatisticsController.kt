package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.access.Invites
import be.jonathancasters.boardgames.bgg.BggScores
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.games.LabelKind
import be.jonathancasters.boardgames.games.Labels
import be.jonathancasters.boardgames.games.averageText
import be.jonathancasters.boardgames.interest.Interests
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.PlayCalendar
import be.jonathancasters.boardgames.plays.Plays
import be.jonathancasters.boardgames.ratings.Ratings
import be.jonathancasters.boardgames.visits.VisitCounter
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import java.time.YearMonth
import java.util.Locale

private const val LONGEST_NAME = 14

@Controller
class StatisticsController(
    private val games: Games,
    private val plays: Plays,
    private val ratings: Ratings,
    private val people: People,
    private val labels: Labels,
    private val calendar: PlayCalendar,
    private val interests: Interests,
    private val visits: VisitCounter,
    private val invites: Invites,
    private val bggScores: BggScores,
) {
    @GetMapping("/statistics")
    fun show(@ModelAttribute("me") me: Person, model: Model, locale: Locale): String {
        val everyone = people.all()
        val allGames = games.all()
        val allRatings = ratings.perGame()
        val statistics = Statistics(allGames, plays.all(), allRatings, everyone, calendar.today())
        // A surname only appears next to a name that this person can see
        val raters = allRatings.values.flatMap { it.all }.map { it.person.id }.toSet()
        val names = shortNames(if (me is Owner) everyone else everyone.filter { it.id in raters || it.id == me.id })
        if (me is Owner) {
            model.addAttribute("statistics", statistics)
            model.addAttribute("usage", Usage(visits.all(), everyone, invites.all().keys, YearMonth.from(calendar.today())))
            model.addAttribute("missing", statistics.tasteMap?.missing?.map { names.getValue(it.id) })
            model.addAttribute("tastes", statistics.tasteMap?.places?.map { it.person }?.associateWith(statistics::comparedWith))
        }
        model.addAttribute("isMissing", statistics.tasteMap?.let { me in it.missing })
        model.addAttribute("mine", statistics.of(me, bggScores.all()))
        model.addAttribute("year", statistics.yearOf(me, calendar.start.year))
        val wanted = interests.perGame().filterValues { people -> people.any { it.id == me.id } }.keys
        model.addAttribute("wantsToPlay", allGames.filter { it.id in wanted && it.isInCollection }.sortedBy { it.name })
        model.addAttribute("map", statistics.tasteMap?.let { map -> MapDrawing(map) { names.getValue(it.id) } })
        model.addAttribute("needed", GAMES_NEEDED)
        model.addAttribute("names", names)
        model.addAttribute("numbers", Rounded(locale))
        model.addAttribute("mechanicNames", labels.all(LabelKind.MECHANICS).associate { it.id to it.name(locale) })
        model.addAttribute("ownerName", people.owner().firstName)
        return "statistics"
    }

    /** First names where they are clear, and never longer than a chart has room for. */
    private fun shortNames(people: List<Person>): Map<Long, String> {
        val firstNames = people.groupingBy { it.firstName.lowercase() }.eachCount()
        return people.associate { person ->
            val name = if (firstNames[person.firstName.lowercase()] == 1) person.firstName else person.name
            person.id to if (name.length > LONGEST_NAME) name.take(LONGEST_NAME - 1) + "…" else name
        }
    }

    class Rounded(private val locale: Locale) {
        fun one(number: Double): String = averageText(number.toBigDecimal(), locale)
    }
}
