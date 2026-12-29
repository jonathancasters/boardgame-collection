package be.jonathancasters.boardgames.games

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

private const val COVER_COLOURS = 8

class GameView(game: Game, mechanics: Map<Long, Label>, tags: Map<Long, Label>, locale: Locale, forOwner: Boolean) {
    val id = game.id
    val name = game.name
    val isExpansion = game.isExpansion
    val mechanic = mechanics[game.details.mechanicId]?.name(locale)
    val tags = tags.values.filter { it.id in game.details.tagIds }.map { it.name(locale) }
    val fewestPlayers = game.details.players?.first
    val mostPlayers = game.details.players?.last
    val playtime = game.details.playtimeMinutes
    val weight = game.details.weight?.let { numberText(it, locale) }
    val band = game.weightBand
    val bggAddress = game.details.bggId?.let { "https://boardgamegeek.com/${if (isExpansion) "boardgameexpansion" else "boardgame"}/$it" }

    /** Friends may not learn that a game is for sale. */
    val status = game.status.takeIf { forOwner && it != Status.OWNED }

    val colour = "colour-${(mechanics.keys.indexOf(game.details.mechanicId) + COVER_COLOURS) % COVER_COLOURS}"
}

fun numberText(number: BigDecimal, locale: Locale): String = NumberFormat.getInstance(locale).apply {
    minimumFractionDigits = 1
    maximumFractionDigits = 2
}.format(number)
