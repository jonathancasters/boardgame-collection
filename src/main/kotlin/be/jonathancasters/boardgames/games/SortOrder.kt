package be.jonathancasters.boardgames.games

import be.jonathancasters.boardgames.ratings.GameRatings
import java.text.Collator
import java.util.Locale

/** Ratings run from high to low, with unrated games last. Equal games follow the alphabet. */
enum class SortOrder {
    NAME, OWNER, FRIENDS;

    fun comparator(ratingsOf: (Game) -> GameRatings, locale: Locale): Comparator<Game> {
        val byName = compareBy(Collator.getInstance(locale)) { game: Game -> game.name }
        return when (this) {
            NAME -> byName
            OWNER -> compareBy(nullsLast(reverseOrder<Int>())) { game: Game -> ratingsOf(game).owner?.score }.then(byName)
            FRIENDS -> compareBy(nullsLast(reverseOrder())) { game: Game -> ratingsOf(game).friendsAverage }.then(byName)
        }
    }
}
