package be.jonathancasters.boardgames.nights

import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.access.Invites
import be.jonathancasters.boardgames.bgg.BggOpinions
import be.jonathancasters.boardgames.bgg.BggForGuests
import be.jonathancasters.boardgames.bgg.bggAddress
import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.GameView
import be.jonathancasters.boardgames.games.GameViews
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.games.OtherGame
import be.jonathancasters.boardgames.games.OtherGames
import be.jonathancasters.boardgames.games.Status
import be.jonathancasters.boardgames.games.isCalled
import be.jonathancasters.boardgames.games.rangeText
import be.jonathancasters.boardgames.interest.Interests
import be.jonathancasters.boardgames.loans.Loans
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Initials
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.people.clearNames
import be.jonathancasters.boardgames.plays.Play
import be.jonathancasters.boardgames.plays.PlayCalendar
import be.jonathancasters.boardgames.plays.Plays
import be.jonathancasters.boardgames.plays.Playtimes
import be.jonathancasters.boardgames.plays.Winners
import be.jonathancasters.boardgames.plays.among
import be.jonathancasters.boardgames.ratings.Ratings
import be.jonathancasters.boardgames.stopwatch.Stopwatch
import be.jonathancasters.boardgames.suggestions.Suggestions
import be.jonathancasters.boardgames.suggestions.Table
import be.jonathancasters.boardgames.suggestions.expansionFor
import java.util.Locale
import org.springframework.stereotype.Component
import org.springframework.ui.Model
import org.springframework.web.util.UriComponentsBuilder

private const val SMALL_GROUP = 3

/** Fills the page of one game night. What is on it depends on who looks. */
@Component
class NightPage(
    private val games: Games,
    private val otherGames: OtherGames,
    private val gameViews: GameViews,
    private val people: People,
    private val invites: Invites,
    private val plays: Plays,
    private val stopwatch: Stopwatch,
    private val ratings: Ratings,
    private val loans: Loans,
    private val interests: Interests,
    private val bggOpinions: BggOpinions,
    private val bgg: BggForGuests,
    private val calendar: PlayCalendar,
    private val settings: AppSettings,
) {
    data class GuestView(val id: Long, val name: String, val initials: Initials, val answer: Answer?, val canSignIn: Boolean)

    data class Choice(
        val game: GameView,
        val votes: Int,
        /** Only for the owner. Friends see how many votes a game has, and not whose. */
        val voters: List<String>,
        val isMine: Boolean,
        val isChosen: Boolean,
        val expansion: String?,
        val playAddress: String,
        /** Null for a game that somebody brings, because the stopwatch is for games on the shelf. */
        val timeAddress: String?,
        val minutes: String?,
        val broughtBy: String?,
        val isBroughtByMe: Boolean,
        /** Who of the people who come won before. */
        val winners: Winners,
    )

    /** One game of the evening, with every time that it was played. */
    data class Played(val name: String, val address: String?, val rounds: List<Round>)

    data class Round(val play: Play, val wasThere: Boolean)

    data class Offer(val id: Long, val name: String, val expansion: String?)

    fun show(night: GameNight, me: Person, model: Model, locale: Locale): String {
        val views = gameViews.seenBy(me, locale)
        val shelf = games.all().filter { it.isInCollection }
        val onShelf = shelf.filter { it.isOnShelf }.associateBy { it.id }
        val brought = otherGames.all().filter { it.id in night.brought }.associate { it.id to asGame(it, night.brought.getValue(it.id).link) }
        val listed = night.ranked { id -> onShelf[id]?.let { views.ratingsOf(it).average } }.mapNotNull { onShelf[it] ?: brought[it] }
        val allPlays = plays.all()
        val playtimes = Playtimes(allPlays)
        val minutes = listed.associateWith { (if (it.id in brought) null else playtimes.of(it.id, night.expected.size + 1)) ?: it.details.playtime }
        val today = calendar.today()
        val isOver = night.isOver(today)
        val links = invites.all()
        val owner = people.owner()
        val group = night.expected.map { it.id }.toSet() + owner.id
        // With so few people, a play of two others would tell a friend who lost
        val isSmall = me is Friend && group.size <= SMALL_GROUP
        val before = allPlays.filter { !isSmall || it.includes(me) }.among(group).groupBy { it.gameId }

        model.addAttribute("night", night)
        model.addAttribute("isOver", isOver)
        model.addAttribute("canVote", !isOver && night.answerOf(me) != Answer.NO)
        model.addAttribute("canSuggest", bgg.isOn)
        model.addAttribute("canBring", !isOver && me is Friend && night.isComing(me))
        model.addAttribute("canLog", night.date in calendar.start..today)
        model.addAttribute("myAnswer", night.answerOf(me))
        model.addAttribute("guests", night.guests.map { GuestView(it.friend.id, it.friend.name, it.friend.initials, it.answer, it.friend.id in links) })
        model.addAttribute("choices", listed.map { choice(night, it, me, owner, if (it.id in brought) views.ofOther(it, "/nights/${night.id}/games/${it.id}/cover") else views.of(it), minutes[it], shelf.filter { other -> other.baseGameId == it.id }, Winners(if (it.id in brought) emptyList() else before[it.id].orEmpty(), lowestWins = false)) })
        model.addAttribute("names", clearNames(people.all()))
        val played = if (night.date.isAfter(today)) emptyList() else playedOn(night, allPlays, group, me)
        model.addAttribute("played", played)
        model.addAttribute("hasPlayed", me is Friend && played.any { game -> game.rounds.any { it.wasThere } })
        model.addAttribute("logAddress", if (me !is Owner || night.date !in calendar.start..today) null else UriComponentsBuilder.fromPath("/plays/new").queryParam("date", night.date).with(night.comingFor(owner), null))
        addLength(night, minutes, model)
        if (me is Owner) {
            model.addAttribute("timed", stopwatch.view(games))
            // A long evening ends after midnight
            model.addAttribute("canTime", night.date in maxOf(today.minusDays(1), calendar.start)..today && stopwatch.now() == null)
        }
        if (me is Owner && !isOver) addPlanning(night, me, onShelf.values, hasRoom = listed.count { it.id in onShelf } < GameNight.MOST_GAMES, model)
        return "night"
    }

    private fun choice(night: GameNight, game: Game, me: Person, owner: Owner, view: GameView, minutes: IntRange?, expansions: List<Game>, winners: Winners): Choice {
        val voters = night.votesFor(game.id)
        val names = clearNames(night.guests.map { it.friend } + owner)
        val players = night.comingFor(owner)
        val broughtBy = night.brought[game.id]?.by
        val needed = expansionFor(night.expected.size + 1, game, expansions)
        return Choice(
            game = view,
            votes = voters.size,
            voters = if (me is Owner) voters.mapNotNull(names::get).sorted() else emptyList(),
            isMine = me.id in night.votes.getValue(game.id),
            isChosen = game.id in night.chosen,
            expansion = needed?.name,
            playAddress = (if (broughtBy == null) UriComponentsBuilder.fromPath("/games/${game.id}/plays/new") else UriComponentsBuilder.fromPath("/plays/new").queryParam("game", "{name}").encode().uriVariables(mapOf("name" to unmistakable(game.id))))
                .queryParam("date", night.date).with(players, needed),
            timeAddress = if (broughtBy == null) UriComponentsBuilder.fromPath("/stopwatch").queryParam("game", game.id).with(players, needed) else null,
            minutes = minutes?.let(::rangeText),
            broughtBy = broughtBy?.let { names[it.id] },
            isBroughtByMe = night.isBroughtBy(me, game.id),
            winners = winners,
        )
    }

    /** What is not on the shelf or on the list of the evening is from the journal of the owner, so only who was there sees it. */
    private fun playedOn(night: GameNight, allPlays: List<Play>, group: Set<Long>, me: Person): List<Played> {
        val (own, others) = games.all().associateBy { it.id } to otherGames.all().associateBy { it.id }
        return allPlays.filter { it.details.date == night.date && it.details.playerIds.intersect(group).size >= 2 }.sortedBy { it.id }.groupBy { it.gameId }.mapNotNull { (id, plays) ->
            val game = own[id]
            val rounds = plays.map { Round(it, wasThere = me is Owner || it.includes(me)) }.filter { it.wasThere || id in night.brought || game?.isInCollection == true }
            val name = game?.name ?: night.brought[id]?.link?.name ?: others.getValue(id).name
            Played(name, game?.takeIf { it.isInCollection }?.address, rounds).takeIf { rounds.isNotEmpty() }
        }
    }

    /** Friends see what BoardGameGeek calls it, and not what the owner typed in his journal. */
    private fun asGame(game: OtherGame, link: LinkedGame?) =
        Game(game.id, code = "", baseGameId = null, Status.OWNED, GameDetails(link?.name ?: game.name, players = link?.players, playtime = link?.playtime, complexity = link?.complexity, bggId = link?.bggId))

    /** The name in the journal, unless the owner has another game with that name. */
    private fun unmistakable(id: Long): String = otherGames.find(id)!!.let { game ->
        game.bggId?.takeIf { games.all().any { own -> own.isCalled(game.name, null) } }?.let { bggAddress(it, isExpansion = false) } ?: game.name
    }

    /** Of what was chosen, or of the whole list while nothing is. */
    private fun addLength(night: GameNight, minutes: Map<Game, IntRange?>, model: Model) {
        val chosen = minutes.filterKeys { it.id in night.chosen }
        val counted = chosen.ifEmpty { minutes }
        val length = EveningLength.of(counted.values.toList())
        model.addAttribute("hasChosen", chosen.isNotEmpty())
        model.addAttribute("length", length)
        model.addAttribute("unknownLength", counted.filterValues { it == null }.keys.map { it.name })
        model.addAttribute("ends", night.time?.let { length?.endsBetween(it) })
    }

    private fun addPlanning(night: GameNight, me: Owner, onShelf: Collection<Game>, hasRoom: Boolean, model: Model) {
        model.addAttribute("link", settings.linkTo("/nights/${night.id}"))
        model.addAttribute("hasRoom", hasRoom)
        model.addAttribute("ideas", ideasFor(night, me))
        model.addAttribute("others", onShelf.filter { it.id !in night.votes }.sortedBy { it.name.lowercase() })
        model.addAttribute(
            "suggestionsAddress",
            UriComponentsBuilder.fromPath("/suggestions").queryParam("players", listOf(me.id) + night.expected.map { it.id })
                .queryParam("guests", 0).queryParam("date", night.date).toUriString(),
        )
    }

    private fun GameNight.comingFor(owner: Owner) = guests.filter { it.answer == Answer.YES }.map { it.friend.id } + owner.id

    private fun UriComponentsBuilder.with(players: List<Long>, expansion: Game?): String =
        queryParam("players", players).apply { expansion?.let { queryParam("expansions", it.id) } }.toUriString()

    /** What suits who probably comes, on that day. */
    private fun ideasFor(night: GameNight, me: Owner): List<Offer> {
        val table = Table(listOf(me) + night.expected)
        val suggestions = Suggestions(table, games.all(), ratings.perGame(), plays.all(), night.date, loans.all(), interests.perGame(), night.votes.keys, bggOpinions.playersPolls())
        return (listOfNotNull(suggestions.best) + suggestions.familiar + suggestions.new).map { Offer(it.game.id, it.game.name, it.expansion?.name) }
    }
}
