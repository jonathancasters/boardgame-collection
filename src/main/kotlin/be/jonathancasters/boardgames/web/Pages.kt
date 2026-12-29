package be.jonathancasters.boardgames.web

import be.jonathancasters.boardgames.access.person
import be.jonathancasters.boardgames.people.Person
import jakarta.servlet.http.HttpServletRequest
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpStatus
import org.springframework.security.web.csrf.CsrfToken
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.ControllerAdvice
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.servlet.LocaleResolver
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver
import org.springframework.web.servlet.view.RedirectView
import java.util.Locale

/** Sends the browser to another page of this app after a form. */
fun goTo(address: String) = RedirectView(address).apply {
    setStatusCode(HttpStatus.SEE_OTHER)
    setExpandUriTemplateVariables(false)
    setExposeModelAttributes(false)
}

@Controller
class HomeController {
    @GetMapping("/")
    fun home() = "home"
}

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
    /** Follows the language of the phone: Dutch when it prefers Dutch, otherwise English. */
    @Bean
    fun localeResolver(): LocaleResolver = AcceptHeaderLocaleResolver().apply {
        supportedLocales = listOf(Locale.ENGLISH, Locale.forLanguageTag("nl"))
        setDefaultLocale(Locale.ENGLISH)
    }
}
