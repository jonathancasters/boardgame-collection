package be.jonathancasters.boardgames.games

import arrow.core.EitherNel
import arrow.core.raise.Raise
import arrow.core.raise.either
import arrow.core.raise.ensure
import arrow.core.raise.zipOrAccumulate
import be.jonathancasters.boardgames.bgg.BggGame
import be.jonathancasters.boardgames.bgg.bggIdFrom
import be.jonathancasters.boardgames.cleanLine
import be.jonathancasters.boardgames.cleanText
import be.jonathancasters.boardgames.forSearch
import be.jonathancasters.boardgames.optional
import be.jonathancasters.boardgames.webAddressFrom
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
    val rulesVideo: String = "",
    val languages: Set<BoxLanguage> = emptySet(),
    /** The wish that came true with this game. */
    val wish: Long? = null,
    /** The game as it was played elsewhere before. */
    val playedElsewhere: Long? = null,
    /** The game on BoardGameGeek that filled in this form before. */
    val filledFrom: Int? = null,
) {
    constructor(details: GameDetails, locale: Locale) : this(
        name = details.name,
        mechanic = details.mechanicId?.toString().orEmpty(),
        extraMechanics = details.extraMechanicIds,
        minPlayers = details.players?.first?.toString().orEmpty(),
        maxPlayers = details.players?.last?.toString().orEmpty(),
        minPlaytime = details.playtime?.first?.toString().orEmpty(),
        maxPlaytime = details.playtime?.takeIf { it.first != it.last }?.last?.toString().orEmpty(),
        complexity = details.complexity?.let { numberText(it, locale) }.orEmpty(),
        bgg = details.bggId?.toString().orEmpty(),
        tags = details.tagIds,
        description = details.description.orEmpty(),
        rulesVideo = details.rulesVideo.orEmpty(),
        languages = details.languages,
    )
}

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
    VIDEO_INVALID("rulesVideo"),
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
        { optional(rulesVideo, GameProblem.VIDEO_INVALID, ::webAddressFrom) },
    ) { name, mechanic, _, players, playtime, complexity, bggId, description, video ->
        GameDetails(name, mechanic, players, playtime, complexity, bggId, tags, description, extraMechanics - setOfNotNull(mechanic), video, languages)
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

private val notInAddress = Regex("[^\\p{L}\\p{N}]")

/** The number decides. Without a number the name does, whatever its capitals, accents and punctuation, because an address has none. */
fun isSame(name: String, bggId: Int?, otherName: String, otherBggId: Int?): Boolean {
    fun letters(text: String) = text.forSearch().let { it.replace(notInAddress, "").ifEmpty { it } }
    return if (bggId != null && otherBggId != null) bggId == otherBggId else letters(name) == letters(otherName)
}
