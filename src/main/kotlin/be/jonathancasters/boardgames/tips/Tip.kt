package be.jonathancasters.boardgames.tips

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import be.jonathancasters.boardgames.cleanLine
import be.jonathancasters.boardgames.cleanText
import be.jonathancasters.boardgames.games.BggPage
import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.isSame
import be.jonathancasters.boardgames.optional
import be.jonathancasters.boardgames.people.Friend

/** A game that a friend thinks the owner should look at. */
data class Tip(val id: Long, val from: Friend, val details: TipDetails, val isHandled: Boolean) {
    /** Somebody tapped twice. */
    fun isRepeatedBy(other: TipDetails) = !isHandled && details == other
}

data class TipDetails(val name: String, val bggId: Int?, val reason: String?)

enum class TipProblem { NAME_MISSING, NAME_TOO_LONG, REASON_TOO_LONG, ON_SHELF, ALREADY_TOLD, ENOUGH }

/** The form as it was typed. */
data class TipForm(val name: String = "", val reason: String = "") {

    /** Instead of a name, people can paste the address on BoardGameGeek. */
    fun toDetails(onShelf: List<Game>, mine: List<Tip>): Either<TipProblem, TipDetails> = either {
        val page = BggPage.from(name)
        val title = page?.name ?: name.cleanLine()
        ensure(title.isNotEmpty()) { TipProblem.NAME_MISSING }
        ensure(title.length <= 150) { TipProblem.NAME_TOO_LONG }
        val why = optional(reason.cleanText(), TipProblem.REASON_TOO_LONG) { text -> text.takeIf { it.length <= 300 } }
        ensure(onShelf.none { isSame(title, page?.bggId, it.name, it.details.bggId) }) { TipProblem.ON_SHELF }
        val details = TipDetails(title, page?.bggId, why)
        val others = mine.filterNot { it.isRepeatedBy(details) }
        ensure(others.none { isSame(title, page?.bggId, it.details.name, it.details.bggId) }) { TipProblem.ALREADY_TOLD }
        ensure(others.count { !it.isHandled } < MOST_OPEN) { TipProblem.ENOUGH }
        details
    }

    private companion object { const val MOST_OPEN = 10 }
}
