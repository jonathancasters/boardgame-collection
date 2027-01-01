package be.jonathancasters.boardgames.games

import arrow.core.EitherNel
import arrow.core.raise.Raise
import arrow.core.raise.either
import arrow.core.raise.ensure
import arrow.core.raise.zipOrAccumulate
import be.jonathancasters.boardgames.bgg.BggGame
import be.jonathancasters.boardgames.cleanLine
import be.jonathancasters.boardgames.cleanText
import be.jonathancasters.boardgames.forSearch
import be.jonathancasters.boardgames.optional
import java.math.BigDecimal
import java.util.Locale

/** The form as it was typed, so nothing is lost when something needs a correction. */
data class GameForm(
    val name: String = "",
    val mechanic: String = "",
    val extraMechanics: Set<Long> = emptySet(),
    val minPlayers: String = "",
    val maxPlayers: String = "",
    val minPlaytime: String = "",
    val maxPlaytime: String = "",
    val complexity: String = "",
    val bgg: String = "",
    val tags: Set<Long> = emptySet(),
    val description: String = "",
    /** The wish that came true with this game. */
    val wish: Long? = null,
    /** The game as it was played elsewhere before. */
    val playedElsewhere: Long? = null,
    /** The game on BoardGameGeek that filled in this form before. */
    val filledFrom: Int? = null,
)

/** What was filled in before stays. */
fun GameForm.filledWith(game: BggGame, locale: Locale): GameForm {
    val hasPlayers = (minPlayers + maxPlayers).isNotBlank()
    val hasPlaytime = (minPlaytime + maxPlaytime).isNotBlank()
    fun Int?.typed() = this?.toString().orEmpty()
    return copy(
        name = name.ifBlank { game.name },
        minPlayers = if (hasPlayers) minPlayers else game.players?.first.typed(),
        maxPlayers = if (hasPlayers) maxPlayers else game.players?.last.typed(),
        minPlaytime = if (hasPlaytime) minPlaytime else game.playtime?.first.typed(),
        maxPlaytime = if (hasPlaytime) maxPlaytime else game.playtime?.takeIf { it.first != it.last }?.last.typed(),
        complexity = complexity.ifBlank { game.complexity?.let { numberText(it, locale) }.orEmpty() },
        bgg = game.id.toString(),
        filledFrom = game.id,
    )
}

/** For after a wrong choice: what that game filled in goes, unless somebody changed it since. */
fun GameForm.without(game: BggGame, locale: Locale): GameForm {
    val filled = GameForm().filledWith(game, locale)
    val isSamePlayers = minPlayers == filled.minPlayers && maxPlayers == filled.maxPlayers
    val isSamePlaytime = minPlaytime == filled.minPlaytime && maxPlaytime == filled.maxPlaytime
    return copy(
        name = if (name == filled.name) "" else name,
        minPlayers = if (isSamePlayers) "" else minPlayers,
        maxPlayers = if (isSamePlayers) "" else maxPlayers,
        minPlaytime = if (isSamePlaytime) "" else minPlaytime,
        maxPlaytime = if (isSamePlaytime) "" else maxPlaytime,
        complexity = if (complexity == filled.complexity) "" else complexity,
    )
}

enum class GameProblem(val field: String) {
    NAME_MISSING("name"),
    NAME_TOO_LONG("name"),
    MECHANIC_MISSING("mechanic"),
    MECHANICS_TOO_MANY("extraMechanics"),
    PLAYERS_INVALID("players"),
    PLAYERS_INCOMPLETE("players"),
    PLAYERS_REVERSED("players"),
    PLAYTIME_INVALID("playtime"),
    PLAYTIME_REVERSED("playtime"),
    COMPLEXITY_INVALID("complexity"),
    BGG_INVALID("bgg"),
    BGG_TAKEN("bgg"),
    DESCRIPTION_TOO_LONG("description"),
    IN_USE("delete"),
}

/** Reports everything that needs a correction at once. */
fun GameForm.toDetails(isExpansion: Boolean): EitherNel<GameProblem, GameDetails> = either {
    zipOrAccumulate(
        { nameFrom(name) },
        { mechanicFrom(mechanic, isRequired = !isExpansion) },
        { ensure((extraMechanics - setOfNotNull(mechanic.toLongOrNull())).size <= 3) { GameProblem.MECHANICS_TOO_MANY } },
        { playersFrom(minPlayers, maxPlayers) },
        { playtimeFrom(minPlaytime, maxPlaytime) },
        { optional(complexity, GameProblem.COMPLEXITY_INVALID, ::complexityFrom) },
        { optional(bgg, GameProblem.BGG_INVALID, ::bggIdFrom) },
        { optional(description.cleanText().takeUnless { it.cleanLine().isEmpty() }.orEmpty(), GameProblem.DESCRIPTION_TOO_LONG) { text -> text.takeIf { it.length <= 500 } } },
    ) { name, mechanic, _, players, playtime, complexity, bggId, description ->
        GameDetails(name, mechanic, players, playtime, complexity, bggId, tags, description, extraMechanics - setOfNotNull(mechanic))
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

/** One number is enough, and then it always takes that long. */
private fun Raise<GameProblem>.playtimeFrom(typedShortest: String, typedLongest: String): IntRange? {
    fun minutes(typed: String) =
        optional(typed, GameProblem.PLAYTIME_INVALID) { it.toIntOrNull()?.takeIf { minutes -> minutes in 1..6000 } }

    val shortest = minutes(typedShortest)
    val longest = minutes(typedLongest)
    val from = shortest ?: longest ?: return null
    val to = longest ?: from
    ensure(from <= to) { GameProblem.PLAYTIME_REVERSED }
    return from..to
}

private val complexityNotation = Regex("\\d(?:[.,]\\d{1,2})?")

private fun complexityFrom(text: String): BigDecimal? =
    text.takeIf(complexityNotation::matches)?.replace(',', '.')?.toBigDecimal()
        ?.takeIf { it >= BigDecimal(1) && it <= BigDecimal(5) }

private val bggAddress = Regex("boardgamegeek\\.com/boardgame(?:expansion)?/(\\d+)")

fun bggIdFrom(text: String): Int? =
    (bggAddress.find(text)?.groupValues?.get(1) ?: text).toIntOrNull()?.takeIf { it > 0 }

/** What an address on BoardGameGeek tells: its number and, without punctuation, its name. */
data class BggPage(val bggId: Int, val name: String) {
    companion object {
        private val address = Regex("^\\S*boardgamegeek\\.com/boardgame(?:expansion)?/(\\d+)(?:/([\\w-]+))?\\S*$", RegexOption.IGNORE_CASE)

        fun from(typed: String): BggPage? = address.find(typed.trim())?.destructured?.let { (number, name) ->
            number.toIntOrNull()?.takeIf { it > 0 }?.let { BggPage(it, readable(name)) }
        }
    }
}

/** "dragon-eclipse" is shown as "Dragon eclipse". */
fun readable(partOfAddress: String): String = partOfAddress.replace('-', ' ').trim().replaceFirstChar(Char::uppercase)

private val notInAddress = Regex("[^\\p{L}\\p{N}]")

/** The number decides. Without a number the name does, whatever its capitals, accents and punctuation, because an address has none. */
fun isSame(name: String, bggId: Int?, otherName: String, otherBggId: Int?): Boolean {
    fun letters(text: String) = text.forSearch().let { it.replace(notInAddress, "").ifEmpty { it } }
    return if (bggId != null && otherBggId != null) bggId == otherBggId else letters(name) == letters(otherName)
}
