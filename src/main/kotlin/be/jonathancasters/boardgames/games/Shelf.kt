package be.jonathancasters.boardgames.games

import java.text.Collator
import java.util.Locale

/** By complexity, the shelf is divided. Every other order gives one list, with games without that fact last. */
enum class SortOrder { COMPLEXITY, NAME, OWNER, FRIENDS, PLAYS }

/** How the expansions of one game can stand. The first one counts when nobody chose. */
val EXPANSION_ORDERS = listOf(SortOrder.NAME, SortOrder.PLAYS, SortOrder.OWNER)

/** Without a name when the shelf is not divided. */
data class ShelfPart(val name: Name?, val games: List<GameView>) {
    data class Name(val level: ComplexityLevel?)
}

fun arrange(games: List<GameView>, order: SortOrder, locale: Locale): List<ShelfPart> {
    val byName = games.sortedWith(compareBy(Collator.getInstance(locale)) { it.name })
    fun highestFirst(fact: (GameView) -> Double?) =
        listOf(ShelfPart(null, byName.sortedWith(compareBy(nullsLast(reverseOrder()), fact))))

    if (games.isEmpty()) return emptyList()
    return when (order) {
        SortOrder.NAME -> listOf(ShelfPart(null, byName))
        SortOrder.OWNER -> highestFirst { it.ownerRating?.score?.toDouble() }
        SortOrder.FRIENDS -> highestFirst { it.exactFriendsAverage?.toDouble() }
        SortOrder.PLAYS -> highestFirst { it.plays?.count?.toDouble() }
        SortOrder.COMPLEXITY -> byName.groupBy { it.level }.toSortedMap(nullsLast()).map { (level, part) -> ShelfPart(ShelfPart.Name(level), part) }
    }
}
