package be.jonathancasters.boardgames.games

import arrow.core.EitherNel
import arrow.core.raise.Raise
import arrow.core.raise.either
import arrow.core.raise.ensure
import arrow.core.raise.ensureNotNull
import arrow.core.raise.zipOrAccumulate
import be.jonathancasters.boardgames.cleanLine
import java.math.BigDecimal

/** The form as it was typed, so nothing is lost when something needs a correction. */
data class GameForm(
    val name: String = "",
    val mechanic: String = "",
    val minPlayers: String = "",
    val maxPlayers: String = "",
    val playtime: String = "",
    val complexity: String = "",
    val bgg: String = "",
    val tags: Set<Long> = emptySet(),
    /** The wish that came true with this game. */
    val wish: Long? = null,
)

enum class GameProblem(val field: String) {
    NAME_MISSING("name"),
    NAME_TOO_LONG("name"),
    MECHANIC_MISSING("mechanic"),
    PLAYERS_INVALID("players"),
    PLAYERS_INCOMPLETE("players"),
    PLAYERS_REVERSED("players"),
    PLAYTIME_INVALID("playtime"),
    COMPLEXITY_INVALID("complexity"),
    BGG_INVALID("bgg"),
    BGG_TAKEN("bgg"),
    IN_USE("delete"),
}

/** Reports everything that needs a correction at once. */
fun GameForm.toDetails(isExpansion: Boolean): EitherNel<GameProblem, GameDetails> = either {
    zipOrAccumulate(
        { nameFrom(name) },
        { mechanicFrom(mechanic, isRequired = !isExpansion) },
        { playersFrom(minPlayers, maxPlayers) },
        { optional(playtime, GameProblem.PLAYTIME_INVALID) { it.toIntOrNull()?.takeIf { minutes -> minutes in 1..6000 } } },
        { optional(complexity, GameProblem.COMPLEXITY_INVALID, ::complexityFrom) },
        { optional(bgg, GameProblem.BGG_INVALID, ::bggIdFrom) },
    ) { name, mechanic, players, playtime, complexity, bggId ->
        GameDetails(name, mechanic, players, playtime, complexity, bggId, tags)
    }
}

private fun Raise<GameProblem>.nameFrom(typed: String): String {
    val name = typed.cleanLine()
    ensure(name.isNotEmpty()) { GameProblem.NAME_MISSING }
    ensure(name.length <= 150) { GameProblem.NAME_TOO_LONG }
    return name
}

private fun Raise<GameProblem>.mechanicFrom(typed: String, isRequired: Boolean): Long? =
    typed.toLongOrNull().also { ensure(it != null || !isRequired) { GameProblem.MECHANIC_MISSING } }

private fun Raise<GameProblem>.playersFrom(typedFewest: String, typedMost: String): IntRange? {
    fun count(typed: String) =
        optional(typed, GameProblem.PLAYERS_INVALID) { it.toIntOrNull()?.takeIf { count -> count in 1..99 } }

    val fewest = count(typedFewest)
    val most = count(typedMost)
    if (fewest == null && most == null) return null
    ensure(fewest != null && most != null) { GameProblem.PLAYERS_INCOMPLETE }
    ensure(fewest <= most) { GameProblem.PLAYERS_REVERSED }
    return fewest..most
}

fun <P, T : Any> Raise<P>.optional(typed: String, problem: P, parse: (String) -> T?): T? =
    typed.trim().ifEmpty { null }?.let { ensureNotNull(parse(it)) { problem } }

private val complexityNotation = Regex("\\d(?:[.,]\\d{1,2})?")

private fun complexityFrom(text: String): BigDecimal? =
    text.takeIf(complexityNotation::matches)?.replace(',', '.')?.toBigDecimal()
        ?.takeIf { it >= BigDecimal(1) && it <= BigDecimal(5) }

private val bggAddress = Regex("boardgamegeek\\.com/boardgame(?:expansion)?/(\\d+)")

fun bggIdFrom(text: String): Int? =
    (bggAddress.find(text)?.groupValues?.get(1) ?: text).toIntOrNull()?.takeIf { it > 0 }
