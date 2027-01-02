package be.jonathancasters.boardgames.bgg

import kotlin.math.sqrt

enum class TermKind(val onBgg: String) { CATEGORY("boardgamecategory"), MECHANISM("boardgamemechanic") }

/** The number leads to an explanation. */
data class BggTerm(val kind: TermKind, val id: Int, val name: String) {
    val address get() = "https://boardgamegeek.com/${kind.onBgg}/$id"
}

/** What BoardGameGeek files a game under, in its own words. */
data class Kinds(val categories: Set<String> = emptySet(), val mechanisms: Set<String> = emptySet()) {
    private val all = categories + mechanisms

    val isCooperative get() = "Cooperative Game" in mechanisms

    /** From 0 for nothing in common to 1. Sharing half is as alike as two different games get. */
    fun likeness(other: Kinds): Double =
        if (all.isEmpty() || other.all.isEmpty()) 0.0
        else (2 * all.intersect(other.all).size / sqrt(all.size.toDouble() * other.all.size)).coerceAtMost(1.0)
}
