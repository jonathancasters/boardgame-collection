package be.jonathancasters.boardgames.language

import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.access.person
import be.jonathancasters.boardgames.access.safeReturnAddress
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.rememberOnDevice
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders
import org.springframework.stereotype.Component
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.servlet.LocaleResolver
import java.util.Locale

enum class Language(val code: String) {
    ENGLISH("en"), DUTCH("nl");

    val locale: Locale = Locale.forLanguageTag(code)

    companion object {
        fun of(code: String?): Language? = entries.find { it.code == code }
    }
}

private const val LANGUAGE_COOKIE = "boardgames_language"

fun HttpServletRequest.languageOfDevice(): Language? =
    Language.of(cookies?.firstOrNull { it.name == LANGUAGE_COOKIE }?.value)

/** Dutch, unless the phone or browser is in English. */
private fun HttpServletRequest.languageOfPhone(): Language =
    if (getHeader(HttpHeaders.ACCEPT_LANGUAGE) != null && locale.language == Language.ENGLISH.code) Language.ENGLISH else Language.DUTCH

@Component("localeResolver")
class ChosenLanguage : LocaleResolver {
    override fun resolveLocale(request: HttpServletRequest): Locale =
        (request.person?.language ?: request.languageOfDevice() ?: request.languageOfPhone()).locale

    override fun setLocale(request: HttpServletRequest, response: HttpServletResponse?, locale: Locale?) =
        throw UnsupportedOperationException("The language is chosen through LanguageController")
}

@Controller
class LanguageController(private val people: People, private val settings: AppSettings) {

    @PostMapping("/language")
    fun choose(
        @RequestParam language: Language,
        @RequestParam to: String?,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ): Any {
        request.person?.let { people.rememberLanguage(it, language) }
        response.rememberOnDevice(LANGUAGE_COOKIE, language.code, settings)
        return goTo(safeReturnAddress(to))
    }
}
