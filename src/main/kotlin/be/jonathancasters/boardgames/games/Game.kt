package be.jonathancasters.boardgames.games

import be.jonathancasters.boardgames.forSearch
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.Person
import java.math.BigDecimal

enum class Status { OWNED, FOR_SALE, SOLD }

/** Each level covers one point of the BGG complexity, which runs from 1 to 5. */
enum class ComplexityLevel(val middle: Double) {
    EASY(1.5), NORMAL(2.5), CHALLENGING(3.5), HARD(4.5);

    companion object {
        fun of(complexity: BigDecimal): ComplexityLevel = when {
            complexity < BigDecimal(2) -> EASY
            complexity <= BigDecimal(3) -> NORMAL
            complexity <= BigDecimal(4) -> CHALLENGING
            else -> HARD
        }
    }
}

/** On the box and the cards. */
enum class BoxLanguage { DUTCH, ENGLISH }

data class GameDetails(
    val name: String,
    val mechanicId: Long? = null,
    val players: IntRange? = null,
    /** In minutes. */
    val playtime: IntRange? = null,
    val complexity: BigDecimal? = null,
    val bggId: Int? = null,
    val tagIds: Set<Long> = emptySet(),
    /** What the game is about, in the words of the owner. */
    val description: String? = null,
    /** Next to the main one. */
    val extraMechanicIds: Set<Long> = emptySet(),
    /** An address, for who forgot how it goes. */
    val rulesVideo: String? = null,
    val languages: Set<BoxLanguage> = emptySet(),
) {
    val allMechanicIds get() = extraMechanicIds + setOfNotNull(mechanicId)
}

/** The code is printed on the box and never changes. */
data class Game(
    val id: Long,
    val code: String,
    val baseGameId: Long?,
    val status: Status,
    val details: GameDetails,
    /** Its main mechanic is "Other". */
    val isUnlikeOthers: Boolean = false,
) {
    /** The main mechanic, when it says something about the game. */
    val kind get() = details.mechanicId.takeUnless { isUnlikeOthers }
    val allKinds get() = details.extraMechanicIds + setOfNotNull(kind)
    val isExpansion get() = baseGameId != null
    val address get() = if (baseGameId == null) "/games/$id" else "/games/$baseGameId#expansion-$id"
    val isInCollection get() = status != Status.SOLD

    /** A base game, as it stands on the shelf. */
    val isOnShelf get() = isInCollection && !isExpansion
    val name get() = details.name
    val level get() = details.complexity?.let(ComplexityLevel::of)

    fun isVisibleTo(person: Person) = person is Owner || isInCollection
}

data class CollectionFilter(
    val search: String = "",
    val mechanicId: Long? = null,
    val level: ComplexityLevel? = null,
    val players: Int? = null,
    val tagIds: Set<Long> = emptySet(),
    val status: Status? = null,
    /** The most time there is. */
    val minutes: Int? = null,
    val language: BoxLanguage? = null,
) {
    val isEmpty get() = this == CollectionFilter()

    /** An expansion is found through its base game. */
    fun matches(game: Game, expansions: List<Game>): Boolean =
        (hasStatus(game) || (status != null && expansions.any(::hasStatus))) &&
            (mechanicId == null || mechanicId in game.details.allMechanicIds) &&
            (level == null || game.level == level) &&
            (players == null || game.details.players?.contains(players) == true) &&
            (minutes == null || game.details.playtime?.let { it.last <= minutes } == true) &&
            (language == null || language in game.details.languages) &&
            game.details.tagIds.containsAll(tagIds) &&
            (isNamed(game) || expansions.any { hasStatus(it) && isNamed(it) })

    private fun hasStatus(game: Game) = if (status == null) game.isInCollection else game.status == status

    private fun isNamed(game: Game) = search.forSearch() in game.name.forSearch()
}
