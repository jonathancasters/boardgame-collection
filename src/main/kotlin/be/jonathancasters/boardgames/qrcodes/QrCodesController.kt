package be.jonathancasters.boardgames.qrcodes

import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestParam
import java.text.Collator
import java.util.Locale

@Controller
class QrCodesController(private val games: Games, private val settings: AppSettings) {
    data class Label(val name: String?, val code: QrCode)

    @GetMapping("/g/{code}")
    fun scan(@PathVariable code: String): Any = goTo((games.findByCode(code) ?: notFound()).address)

    @GetMapping("/qr-codes")
    fun choose(model: Model, locale: Locale): String {
        model.addAttribute("canPrint", settings.hasLastingAddress)
        model.addAttribute("games", printableGames(locale))
        return "qr-codes"
    }

    @GetMapping("/qr-codes/print")
    fun print(
        @RequestParam game: Set<Long>?,
        @RequestParam(defaultValue = "false") collection: Boolean,
        model: Model,
        locale: Locale,
    ): Any {
        if (!settings.hasLastingAddress) return goTo("/qr-codes")
        if (game.isNullOrEmpty() && !collection) return goTo("/qr-codes?nothing")
        val collectionLabel = if (collection) listOf(Label(null, QrCode.of(settings.linkTo("/")))) else emptyList()
        val gameLabels = printableGames(locale).filter { it.id in game.orEmpty() }
            .map { Label(it.name, QrCode.of(settings.linkTo("/g/${it.code}"))) }
        model.addAttribute("labels", collectionLabel + gameLabels)
        return "qr-codes-print"
    }

    private fun printableGames(locale: Locale) =
        games.all().filter { it.isInCollection && !it.isExpansion }.sortedWith(compareBy(Collator.getInstance(locale)) { it.name })
}
