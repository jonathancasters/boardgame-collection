package be.jonathancasters.boardgames.games

import be.jonathancasters.boardgames.forSearch
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.Person
import java.math.BigDecimal

enum class Status { OWNED, FOR_SALE, SOLD }

enum class WeightBand { LIGHT, MEDIUM, HEAVY }

fun bandOf(weight: BigDecimal): WeightBand = when {
    weight < BigDecimal(2) -> WeightBand.LIGHT
    weight <= BigDecimal(3) -> WeightBand.MEDIUM
    else -> WeightBand.HEAVY
}

data class GameDetails(
    val name: String,
    val mechanicId: Long? = null,
    val players: IntRange? = null,
    val playtimeMinutes: Int? = null,
    val weight: BigDecimal? = null,
    val bggId: Int? = null,
    val tagIds: Set<Long> = emptySet(),
)

/** The code is printed on the box and never changes. */
data class Game(val id: Long, val code: String, val baseGameId: Long?, val status: Status, val details: GameDetails) {
    val isExpansion get() = baseGameId != null
    val address get() = if (baseGameId == null) "/games/$id" else "/games/$baseGameId#expansion-$id"
    val isInCollection get() = status != Status.SOLD
    val name get() = details.name
    val weightBand get() = details.weight?.let(::bandOf)

    fun isVisibleTo(person: Person) = person is Owner || isInCollection
}

data class CollectionFilter(
    val search: String = "",
    val mechanicId: Long? = null,
    val band: WeightBand? = null,
    val players: Int? = null,
    val tagIds: Set<Long> = emptySet(),
    val status: Status? = null,
) {
    val isEmpty get() = this == CollectionFilter()

    /** An expansion is found through its base game. */
    fun matches(game: Game, expansions: List<Game>): Boolean =
        (hasStatus(game) || (status != null && expansions.any(::hasStatus))) &&
            (mechanicId == null || game.details.mechanicId == mechanicId) &&
            (band == null || game.weightBand == band) &&
            (players == null || game.details.players?.contains(players) == true) &&
            game.details.tagIds.containsAll(tagIds) &&
            (isNamed(game) || expansions.any { hasStatus(it) && isNamed(it) })

    private fun hasStatus(game: Game) = if (status == null) game.isInCollection else game.status == status

    private fun isNamed(game: Game) = search.forSearch() in game.name.forSearch()
}
