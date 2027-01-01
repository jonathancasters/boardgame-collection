package be.jonathancasters.boardgames.translation

import be.jonathancasters.boardgames.access.safeReturnAddress
import be.jonathancasters.boardgames.cleanText
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import java.util.Locale

@Controller
@RequestMapping("/translations/{id}")
class TranslationsController(private val translations: Translations) {

    @GetMapping
    fun show(@PathVariable id: Long, @RequestParam to: String?, model: Model, locale: Locale): String {
        val translation = translations.find(id) ?: notFound()
        return form(translation, translation.english, to, model, locale)
    }

    @PostMapping
    fun correct(@PathVariable id: Long, @RequestParam english: String, @RequestParam to: String?, model: Model, locale: Locale, response: HttpServletResponse): Any {
        val translation = translations.find(id) ?: notFound()
        val text = english.cleanText()
        if (text.length !in 1..MAX_TRANSLATION_LENGTH) {
            response.status = HttpStatus.UNPROCESSABLE_CONTENT.value()
            model.addAttribute("hasProblem", true)
            return form(translation, english, to, model, locale)
        }
        translations.correct(id, text)
        return goTo(safeReturnAddress(to))
    }

    private fun form(translation: Translation, english: String, to: String?, model: Model, locale: Locale): String {
        model.addAttribute("translation", translation)
        model.addAttribute("from", translation.from(locale))
        model.addAttribute("english", english)
        model.addAttribute("to", safeReturnAddress(to))
        return "translation"
    }
}
