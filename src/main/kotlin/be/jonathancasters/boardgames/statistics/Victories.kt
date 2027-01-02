package be.jonathancasters.boardgames.statistics

import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.plays.Competed
import be.jonathancasters.boardgames.plays.Ending
import be.jonathancasters.boardgames.plays.Play
import be.jonathancasters.boardgames.plays.Together
import kotlin.math.roundToInt

private const val AS_LUCK = 1.0

/** With fewer plays, somebody lucky looks like a champion. */
private const val PLAYS_FOR_A_RATIO = 10
private const val PLAYS_FOR_LUCK = 5
private const val WINS_FOR_A_BEST_GAME = 2
private const val PODIUM = 3

/** How often somebody won, of the plays that somebody won. By luck is how often everyone wins when all are equally good. */
data class Wins(val person: Person, val won: Int, val of: Int, val byLuck: Double) {
    /** As it is shown, so equal numbers share a place. */
    val ratio = (won / byLuck * 10).roundToInt() / 10.0
    val hasRatio = of >= PLAYS_FOR_A_RATIO
}

data class Ranked(val place: Int, val wins: Wins)

/** Who won against other people, in some plays. Ties and teams need nothing extra: two against two gives everyone a half. */
class Victories(plays: List<Play>, people: List<Person>) {
    private val finished = plays.filter { it.result is Competed && it.tableSize > 1 }

    private val perPerson: List<Wins> = people.mapNotNull { person ->
        val joined = finished.filter { person.id in it.details.playerIds }.map { it to it.result as Competed }
        if (joined.isEmpty()) null
        else Wins(person, joined.count { (_, result) -> person.id in result.winners }, joined.size, joined.sumOf { (play, result) -> (result.winners.size + result.othersWon) / play.tableSize.toDouble() })
    }

    val isEmpty = finished.isEmpty()

    /** Nobody is shown as the last one: the others only see the podium, and where they are themselves. */
    fun mostWins(me: Person): List<Ranked> = ranked(perPerson) { it.won.toDouble() }.filter { it.wins.person == me || me is Owner || (it.place <= PODIUM && it.wins.won > 0) }

    /** Nobody hears that they win less often than by luck. */
    fun bestRatio(me: Person): List<Ranked> =
        ranked(perPerson.filter { it.hasRatio }) { it.ratio }.filter { me is Owner || (it.wins.ratio >= AS_LUCK && (it.place <= PODIUM || it.wins.person == me)) }

    private fun ranked(wins: List<Wins>, by: (Wins) -> Double) =
        wins.map { Ranked(wins.count { other -> by(other) > by(it) } + 1, it) }.sortedWith(compareBy({ it.place }, { it.wins.of }, { it.wins.person.name.lowercase() }))
}

/** What one person won, in all years. */
class MyWins(me: Person, allPlays: List<Play>) {
    data class BestGame(val gameId: Long, val won: Int, val of: Int)

    private val mine = allPlays.filter { me.id in it.details.playerIds }
    private val finished = mine.filter { it.result is Competed && it.tableSize > 1 }
    private val together = mine.mapNotNull { (it.result as? Together)?.ending }.filter { it != Ending.SCORED }

    val wins: Wins? = Victories(mine, listOf(me)).mostWins(me).firstOrNull()?.wins
    val byLuck: Double? = wins?.takeIf { it.of >= PLAYS_FOR_LUCK && it.won >= it.byLuck }?.byLuck

    val bestGame: BestGame? = finished.groupBy { it.gameId }
        .map { (game, plays) -> BestGame(game, plays.count { me.id in (it.result as Competed).winners }, plays.size) }
        .filter { it.won >= WINS_FOR_A_BEST_GAME }.maxWithOrNull(compareBy({ it.won }, { -it.of }, { -it.gameId }))

    val beaten = together.count { it == Ending.WON }
    val againstTheGame = together.size
    val isEmpty = wins == null && againstTheGame == 0
}
