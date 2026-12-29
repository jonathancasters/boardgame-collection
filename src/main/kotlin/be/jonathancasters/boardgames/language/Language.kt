package be.jonathancasters.boardgames.language

import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.access.person
import be.jonathancasters.boardgames.access.safeReturnAddress
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.web.goTo
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.context.MessageSource
import org.springframework.http.HttpHeaders
import org.springframework.http.ResponseCookie
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Component
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.servlet.LocaleResolver
import java.time.Duration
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

@Component("localeResolver")
class ChosenLanguage : LocaleResolver {
    override fun resolveLocale(request: HttpServletRequest): Locale =
        (request.person?.language ?: request.languageOfDevice() ?: Language.of(request.locale.language) ?: Language.ENGLISH).locale

    override fun setLocale(request: HttpServletRequest, response: HttpServletResponse?, locale: Locale?) =
        throw UnsupportedOperationException("The language is chosen through LanguageController")
}

@Controller
class LanguageController(private val people: People, private val settings: AppSettings, private val texts: MessageSource) {

    @PostMapping("/language")
    fun choose(
        @RequestParam language: Language,
        @RequestParam to: String?,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ): Any {
        request.person?.let { people.rememberLanguage(it, language) }
        val cookie = ResponseCookie.from(LANGUAGE_COOKIE, language.code)
            .path("/").httpOnly(true).secure(settings.usesHttps).sameSite("Lax").maxAge(Duration.ofDays(365)).build()
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString())
        return goTo(safeReturnAddress(to))
    }

    /** Describes the app for the home screen of a phone. */
    @GetMapping("/app.webmanifest", produces = ["application/manifest+json"])
    fun manifest(locale: Locale): ResponseEntity<Map<String, Any>> {
        val name = texts.getMessage("app.name", null, locale)
        fun icon(size: Int) = mapOf(
            "src" to "/icons/icon-$size.png", "sizes" to "${size}x$size", "type" to "image/png", "purpose" to "any maskable",
        )
        return ResponseEntity.ok(
            mapOf(
                "id" to "/", "start_url" to "/", "scope" to "/", "display" to "standalone",
                "name" to name, "short_name" to name, "lang" to locale.language,
                "background_color" to "#f4e6d0", "theme_color" to "#a3432a",
                "icons" to listOf(icon(192), icon(512)),
            ),
        )
    }
}
