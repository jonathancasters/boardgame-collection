package be.jonathancasters.boardgames.web

import be.jonathancasters.boardgames.access.person
import be.jonathancasters.boardgames.bgg.BoardGameGeek
import be.jonathancasters.boardgames.bgg.GameCovers
import be.jonathancasters.boardgames.notifications.NotifiedDevices
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.translation.DeepL
import jakarta.servlet.RequestDispatcher
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.security.web.csrf.CsrfToken
import org.springframework.web.bind.annotation.ControllerAdvice
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.view.RedirectView
import org.springframework.web.util.UriComponentsBuilder

fun goTo(address: String) = RedirectView(address).apply {
    setStatusCode(HttpStatus.SEE_OTHER)
    setExpandUriTemplateVariables(false)
    setExposeModelAttributes(false)
}

/** For a form that is shown again, with what to correct. */
fun HttpServletResponse.askForCorrection() { status = HttpStatus.UNPROCESSABLE_CONTENT.value() }

fun notFound(): Nothing = throw ResponseStatusException(HttpStatus.NOT_FOUND)

/** A form with a problem is shown at the address it was sent to, which cannot be opened by itself. */
private val pageBehindForm = Regex("^/(?:plays/\\d+/result|(?:games|people|plays|wishes|nights|translations)/\\d+|plays/new|notifications|people|labels|wishes|nights|login|invite|tips|i/[^/]+)")

@ControllerAdvice
class EveryPage(private val bgg: BoardGameGeek, private val covers: GameCovers, private val people: People, private val deepL: DeepL, private val devices: NotifiedDevices) {
    /** BoardGameGeek asks for its logo on everything that uses its data. */
    @ModelAttribute("usesBgg")
    fun usesBgg() = bgg.isOn || covers.hasAny()

    @ModelAttribute("usesDeepL")
    fun usesDeepL() = deepL.isOn

    @ModelAttribute("me")
    fun me(request: HttpServletRequest): Person? = request.person

    /** Visitors do not learn whose collection this is. */
    @ModelAttribute("ownerName")
    fun ownerName(request: HttpServletRequest): String? = request.person?.let { people.owner().firstName }

    @ModelAttribute("canBeNotified")
    fun canBeNotified(request: HttpServletRequest) = request.person?.let(devices::isFor) == true

    @ModelAttribute("look")
    fun look(request: HttpServletRequest): Look? = request.look()

    /** Where the switches for language and look return to. */
    @ModelAttribute("here")
    fun here(request: HttpServletRequest): String {
        val path = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI) as String? ?: request.requestURI
        if (request.method == "GET") return path + (request.queryString?.let { "?$it" } ?: "")
        val page = pageBehindForm.find(path)?.value ?: "/"
        val to = request.getParameter("to") ?: return page
        return UriComponentsBuilder.fromPath(page).queryParam("to", "{to}").encode().buildAndExpand(to).toUriString()
    }

    /** Long pages are sent in pieces, so the cookie behind the forms has to be set before the first piece. */
    @ModelAttribute
    fun prepareForms(request: HttpServletRequest) {
        (request.getAttribute(CsrfToken::class.java.name) as CsrfToken?)?.token
    }
}
