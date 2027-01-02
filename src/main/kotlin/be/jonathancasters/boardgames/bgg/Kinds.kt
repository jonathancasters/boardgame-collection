package be.jonathancasters.boardgames.bgg

import kotlin.math.sqrt

enum class TermKind(val onBgg: String) { CATEGORY("boardgamecategory"), MECHANISM("boardgamemechanic") }

/** The number leads to an explanation. */
data class BggTerm(val kind: TermKind, val id: Int, val name: String) {
    val address get() = "https://boardgamegeek.com/${kind.onBgg}/$id"
}

/** What BoardGameGeek files a game under, in its own words. */
data class Kinds(val categories: Set<String> = emptySet(), val mechanisms: Set<String> = emptySet()) {
    val all get() = categories + mechanisms
}

/** Says how alike games are. Words that many games have say little, such as Hand Management. */
class SharedWords(games: List<Kinds>) {
    private val common: Set<String> = games.flatMap { it.all }.groupingBy { it }.eachCount().filterValues { it >= GAMES_FOR_COMMON && it > games.size * COMMON }.keys

    /** From 0 for nothing in common to 1. Sharing half is as alike as two different games get. */
    fun likeness(one: Kinds, other: Kinds): Double {
        val size = sqrt(weightOf(one.all) * weightOf(other.all))
        return if (size == 0.0) 0.0 else (2 * weightOf(one.all intersect other.all) / size).coerceAtMost(1.0)
    }

    private fun weightOf(words: Set<String>) = words.sumOf { if (it in common) WEIGHT_OF_COMMON else 1.0 }

    private companion object {
        const val GAMES_FOR_COMMON = 5
        const val COMMON = 0.25
        const val WEIGHT_OF_COMMON = 0.25
    }
}
