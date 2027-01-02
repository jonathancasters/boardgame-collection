package be.jonathancasters.boardgames.bgg

/** With fewer votes, one fan decides. */
private const val VOTES_NEEDED = 5

/** With how many players the people on BoardGameGeek like a game best, and with how many most of them would not play it. */
data class PlayersPoll(val best: Set<Int> = emptySet(), val worst: Set<Int> = emptySet()) {

    data class Votes(val best: Int, val good: Int, val bad: Int)

    companion object {
        fun of(votes: Map<Int, Votes>): PlayersPoll {
            val known = votes.filterValues { it.best + it.good + it.bad >= VOTES_NEEDED }
            return PlayersPoll(
                best = known.filterValues { it.best > it.good && it.best > it.bad }.keys,
                worst = known.filterValues { it.bad > it.best + it.good }.keys,
            )
        }
    }
}
