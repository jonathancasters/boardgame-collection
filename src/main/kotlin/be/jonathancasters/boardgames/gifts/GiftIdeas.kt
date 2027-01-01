package be.jonathancasters.boardgames.gifts

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.Status
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.ratings.GameRatings
import be.jonathancasters.boardgames.suggestions.Expectations
import be.jonathancasters.boardgames.wishes.Stage
import be.jonathancasters.boardgames.wishes.Wish

private const val MOST_IDEAS = 5
private const val LOVED = 8

/** In points of the score that the friend is expected to give. */
private const val POINTS_FOR_FAVOURITE = 2.0

/** Only what is for sale now. Nobody can wrap a campaign. */
val Wish.canBeGiven get() = details.stage == Stage.TO_BUY && details.campaign == null

data class GiftIdea(
    val wish: Wish,
    /** The game on the shelf that it expands. */
    val base: Game?,
    /** A game that the friend loves and that looks like this one, or that it expands. */
    val becauseOf: Game?,
    val points: Double,
)

/** What fits the wishes of the owner, the taste of the friend and the budget. The best one comes first. */
class GiftIdeas(
    wishes: List<Wish>,
    /** What somebody is giving already. */
    taken: Set<Long>,
    private val games: List<Game>,
    private val ratings: Map<Long, GameRatings>,
    private val friend: Friend,
    private val mechanicIdsOf: (List<String>) -> Set<Long>,
    budget: Int? = null,
) {
    private val expectations = Expectations(games, ratings)
    private val free = wishes.filter { it.canBeGiven && it.id !in taken }

    /** With a budget, a price that nobody knows could be too high. */
    val withoutPrice: Int = if (budget == null) 0 else free.count { it.details.price == null }

    val found: List<GiftIdea> = free.filter { wish -> budget == null || wish.details.price?.let { it <= budget } == true }
        .map(::idea).sortedWith(compareByDescending<GiftIdea> { it.points }.thenBy { it.wish.details.name.lowercase() }).take(MOST_IDEAS)

    private fun idea(wish: Wish): GiftIdea {
        val base = games.find { it.id == wish.details.baseGameId }
        val game = base ?: asGame(wish)
        return GiftIdea(
            wish = wish,
            base = base,
            becauseOf = base?.takeIf { (ratings[it.id]?.of(friend)?.score ?: 0) >= LOVED } ?: if (base == null) expectations.favouriteLike(game, friend) else null,
            points = expectations.of(friend, game).score + if (wish.isFavourite) POINTS_FOR_FAVOURITE else 0.0,
        )
    }

    /** So it can be compared with the games on the shelf. BoardGameGeek does not say which mechanic is the main one. */
    private fun asGame(wish: Wish) = Game(
        id = -wish.id,
        code = "",
        baseGameId = null,
        status = Status.OWNED,
        details = GameDetails(wish.details.name, players = wish.facts.players, complexity = wish.facts.complexity, extraMechanicIds = mechanicIdsOf(wish.facts.mechanics)),
    )
}

/** What the mechanics of BoardGameGeek are called here, by a part of their name. */
private val ourNames = mapOf(
    "Area Majority" to "Area control", "Auction" to "Auction and bidding", "Bidding" to "Auction and bidding", "Cooperative" to "Cooperative",
    "Deck, Bag" to "Deck building", "Deck Construction" to "Deck building", "Dice Rolling" to "Dice", "Drafting" to "Drafting",
    "Hidden Roles" to "Social deduction", "Traitor" to "Social deduction", "Tile Placement" to "Tile placement",
    "Trick-taking" to "Trick-taking and card play", "Ladder Climbing" to "Trick-taking and card play", "Worker Placement" to "Worker placement",
)

/** In English, as this app starts with them. One that the owner renamed is not recognised. */
fun ourMechanics(onBgg: List<String>): Set<String> =
    onBgg.flatMap { name -> ourNames.filterKeys { name.contains(it, ignoreCase = true) }.values }.toSet()
