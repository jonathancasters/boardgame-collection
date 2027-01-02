package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.access.Invites
import be.jonathancasters.boardgames.bgg.BggOpinions
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.games.LabelKind
import be.jonathancasters.boardgames.games.Labels
import be.jonathancasters.boardgames.games.OtherGames
import be.jonathancasters.boardgames.games.averageText
import be.jonathancasters.boardgames.interest.Interests
import be.jonathancasters.boardgames.loans.Loans
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.people.clearNames
import be.jonathancasters.boardgames.plays.Competed
import be.jonathancasters.boardgames.plays.Play
import be.jonathancasters.boardgames.plays.PlayCalendar
import be.jonathancasters.boardgames.plays.Plays
import be.jonathancasters.boardgames.ratings.Ratings
import be.jonathancasters.boardgames.visits.VisitCounter
import java.time.YearMonth
import java.util.Locale
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.RequestParam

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
    private val loans: Loans,
    private val visits: VisitCounter,
    private val invites: Invites,
    private val bggOpinions: BggOpinions,
    private val otherGames: OtherGames,
) {
    /** Everybody sees what is about themselves. The owner can also compare the others. */
    @GetMapping("/statistics")
    fun mine(@RequestParam year: Int?, @ModelAttribute("me") me: Person, model: Model, locale: Locale): String {
        val everyone = people.all()
        val allGames = games.all()
        val allRatings = ratings.perGame()
        val allPlays = plays.all()
        val counted = Counted(allGames, allPlays, allRatings)
        val rankings = rankings(allPlays, everyone, year)
        val winners = rankings.values.flatMap { it.mostWins(me) + it.bestRatio(me) }.map { it.wins.person.id }
        val taste = TasteStatistics(counted, everyone)
        // A surname only appears next to a name that this person can see
        val raters = allRatings.values.flatMap { it.all }.map { it.person.id }.toSet()
        val names = shortNames(if (me is Owner) everyone else everyone.filter { it.id in raters || it.id in winners || it.id == me.id })
        if (me is Owner) {
            model.addAttribute("missing", taste.map?.missing?.map { names.getValue(it.id) })
            model.addAttribute("tastes", taste.map?.places?.map { it.person }?.associateWith(taste::comparedWith))
        }
        model.addAttribute("isMissing", taste.map?.let { me in it.missing })
        model.addAttribute("mine", taste.of(me, bggOpinions.scores()))
        model.addAttribute("year", MyYear.of(me, counted, year, calendar.today(), firstYear = calendar.start.year))
        val wanted = interests.perGame().filterValues { people -> people.any { it.id == me.id } }.keys
        model.addAttribute("wantsToPlay", allGames.filter { it.id in wanted && it.isInCollection }.sortedBy { it.name.lowercase() })
        model.addAttribute("map", taste.map?.let { map -> MapDrawing(map) { names.getValue(it.id) } })
        model.addAttribute("needed", GAMES_NEEDED)
        model.addAttribute("rankings", rankings)
        model.addAttribute("thisYear", calendar.today().year)
        model.addAttribute("rankingYears", yearsWithWinners(allPlays))
        val wins = MyWins(me, allPlays)
        model.addAttribute("wins", wins)
        model.addAttribute("bestGame", wins.bestGame?.let { best -> allGames.find { it.id == best.gameId }?.name ?: otherGames.find(best.gameId)?.name })
        return show("statistics", names, model, locale)
    }

    /** One year, and all years next to it as soon as those are something else. All years have no number. */
    private fun rankings(allPlays: List<Play>, everyone: List<Person>, asked: Int?): Map<Int?, Victories> {
        val years = yearsWithWinners(allPlays)
        val chosen = chosenYear(years, asked) ?: return emptyMap()
        return listOfNotNull(
            chosen to Victories(allPlays.filter { it.details.date.year == chosen }, everyone),
            if (years.size > 1) null to Victories(allPlays, everyone) else null,
        ).toMap()
    }

    private fun yearsWithWinners(allPlays: List<Play>) = yearsOf(allPlays.filter { it.result is Competed && it.tableSize > 1 })

    @GetMapping("/statistics/collection")
    fun collection(@RequestParam year: Int?, model: Model, locale: Locale): String {
        val everyone = people.all()
        val counted = Counted(games.all(), plays.all(), ratings.perGame())
        val lentOut = loans.all().map { it.gameId }.toSet()
        model.addAttribute("statistics", CollectionStatistics(counted, everyone, interests.perGame(), lentOut, year, calendar.today()))
        model.addAttribute("usage", Usage(visits.all(), everyone, invites.all().keys, YearMonth.from(calendar.today())))
        return show("collection", shortNames(everyone), model, locale)
    }

    private fun show(page: String, names: Map<Long, String>, model: Model, locale: Locale): String {
        model.addAttribute("names", names)
        model.addAttribute("numbers", Rounded(locale))
        model.addAttribute("mechanicNames", labels.all(LabelKind.MECHANICS).associate { it.id to it.name(locale) })
        return page
    }

    /** First names where they are clear, and never longer than a chart has room for. */
    private fun shortNames(people: List<Person>): Map<Long, String> =
        clearNames(people).mapValues { (_, name) -> if (name.length > LONGEST_NAME) name.take(LONGEST_NAME - 1) + "…" else name }

    class Rounded(private val locale: Locale) {
        fun one(number: Double): String = averageText(number.toBigDecimal(), locale)
    }
}
