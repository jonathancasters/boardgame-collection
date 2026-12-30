package be.jonathancasters.boardgames.plays

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.people.Owner
import java.time.LocalDate

enum class Owned { YES, SOLD, NEVER }

data class JournalEntry(val id: Long, val name: String, val bggId: Int?, val owned: Owned, val score: Int?, val plays: List<Play>) {
    val times = plays.sumOf { it.details.times }
    val last: LocalDate = plays.maxOf { it.details.date }
    val places = plays.mapNotNull { it.details.place }.distinct()
}

/** Everything that the owner played in one year, whoever owns the game. */
class Journal(val year: Int, me: Owner, shelf: List<Game>, others: List<OtherGame>, allPlays: List<Play>, scores: Map<Long, Int>) {
    /** A play without players was logged by the owner, without saying who played. */
    private val myPlays = allPlays.filter { it.details.playerIds.isEmpty() || me.id in it.details.playerIds }

    val years: List<Int> = (myPlays.map { it.details.date.year } + year).distinct().sortedDescending()

    val entries: List<JournalEntry> = myPlays.filter { it.details.date.year == year }.groupBy { it.gameId }
        .map { (id, plays) ->
            val game = shelf.find { it.id == id }
            val other = others.find { it.id == id }
            JournalEntry(
                id = id,
                name = game?.name ?: other!!.name,
                bggId = game?.details?.bggId ?: other?.bggId,
                owned = if (game == null) Owned.NEVER else if (game.isInCollection) Owned.YES else Owned.SOLD,
                score = scores[id],
                plays = plays.sortedWith(compareByDescending<Play> { it.details.date }.thenByDescending { it.id }),
            )
        }
        .sortedWith(compareByDescending<JournalEntry> { it.times }.thenByDescending { it.last }.thenBy { it.name })

    val gameCount = entries.size
    val playCount = entries.sumOf { it.times }
    val otherCount = entries.count { it.owned != Owned.YES }
}
