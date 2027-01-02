package be.jonathancasters.boardgames.nights

import be.jonathancasters.boardgames.people.Friend

/** What happened with a game night. Whoever wants to do something with that can listen. */
sealed interface NightNews

data class NightPlanned(val night: GameNight) : NightNews

data class NightChanged(val before: GameNight, val after: GameNight) : NightNews

data class NightCancelled(val night: GameNight) : NightNews

/** With something else than before. */
data class GuestAnswered(val night: GameNight, val friend: Friend, val answer: Answer) : NightNews
