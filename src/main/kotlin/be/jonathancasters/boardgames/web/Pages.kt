package be.jonathancasters.boardgames.web

import be.jonathancasters.boardgames.access.person
import be.jonathancasters.boardgames.people.Person
import jakarta.servlet.http.HttpServletRequest
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpStatus
import org.springframework.security.web.csrf.CsrfToken
import org.springframework.web.bind.annotation.ControllerAdvice
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.LocaleResolver
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver
import org.springframework.web.servlet.view.RedirectView
import java.util.Locale

fun goTo(address: String) = RedirectView(address).apply {
    setStatusCode(HttpStatus.SEE_OTHER)
    setExpandUriTemplateVariables(false)
    setExposeModelAttributes(false)
}

fun notFound(): Nothing = throw ResponseStatusException(HttpStatus.NOT_FOUND)

@ControllerAdvice
class EveryPage {
    @ModelAttribute("me")
    fun me(request: HttpServletRequest): Person? = request.person

    /** Long pages are sent in pieces, so the cookie behind the forms has to be set before the first piece. */
    @ModelAttribute
    fun prepareForms(request: HttpServletRequest) {
        (request.getAttribute(CsrfToken::class.java.name) as CsrfToken?)?.token
    }
}

@Configuration
class LanguageConfig {
    @Bean
    fun localeResolver(): LocaleResolver = AcceptHeaderLocaleResolver().apply {
        supportedLocales = listOf(Locale.ENGLISH, Locale.forLanguageTag("nl"))
        setDefaultLocale(Locale.ENGLISH)
    }
}
