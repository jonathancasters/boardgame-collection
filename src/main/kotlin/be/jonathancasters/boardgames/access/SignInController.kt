package be.jonathancasters.boardgames.access

import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.language.languageOfDevice
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.safeReturnAddress
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import java.time.Duration
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam

@Controller
class SignInController(
    private val ownerLogin: OwnerLogin,
    private val invites: Invites,
    private val sessions: Sessions,
    private val people: People,
    private val settings: AppSettings,
) {
    @GetMapping("/login")
    fun loginPage(@RequestParam to: String?, model: Model): String {
        model.addAttribute("to", safeReturnAddress(to))
        return "login"
    }

    @PostMapping("/login")
    fun login(
        @RequestParam username: String,
        @RequestParam password: String,
        @RequestParam to: String?,
        model: Model,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ): Any {
        val visitor = visitorKey(request.remoteAddr, request.getHeader(settings.visitorHeader), settings.behindProxy)
        return ownerLogin.signIn(visitor, username, password).fold(
            { problem ->
                response.status = when (problem) {
                    LoginProblem.REFUSED -> HttpStatus.TOO_MANY_REQUESTS
                    LoginProblem.WRONG -> HttpStatus.UNAUTHORIZED
                }.value()
                model.addAttribute("problem", problem)
                loginPage(to, model)
            },
            { session -> startOnThisDevice(session, to, request, response) },
        )
    }

    @PostMapping("/logout")
    fun logout(request: HttpServletRequest, response: HttpServletResponse): Any {
        request.deviceToken(settings)?.let(sessions::end)
        response.setDeviceCookie("", Duration.ZERO, settings)
        return goTo("/invite")
    }

    @PostMapping("/people/sign-out-everywhere")
    fun signOutEverywhere(response: HttpServletResponse): Any {
        sessions.endAllOf(people.owner())
        response.setDeviceCookie("", Duration.ZERO, settings)
        return goTo("/login")
    }

    @GetMapping("/invite")
    fun invitePage(@RequestParam to: String?, model: Model, request: HttpServletRequest): Any {
        if (request.person != null) return goTo(safeReturnAddress(to))
        model.addAttribute("to", safeReturnAddress(to))
        return "invite"
    }

    @PostMapping("/invite")
    fun pasteLink(
        @RequestParam link: String,
        @RequestParam to: String?,
        model: Model,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ): Any {
        val session = tokenFromPastedText(link)?.let(invites::signIn)
            ?: return inviteAgain("invite.pasted-wrong", to, model, response)
        return startOnThisDevice(session, to, request, response)
    }

    @GetMapping("/i/{token}")
    fun openLink(@PathVariable token: String, model: Model, request: HttpServletRequest, response: HttpServletResponse): Any {
        val friend = invites.friendWith(token) ?: return inviteAgain("invite.replaced", null, model, response)
        if (friend == request.person) return goTo("/")
        model.addAttribute("friend", friend)
        model.addAttribute("token", token)
        return "invite-confirm"
    }

    @PostMapping("/i/{token}")
    fun confirmLink(@PathVariable token: String, model: Model, request: HttpServletRequest, response: HttpServletResponse): Any {
        val session = invites.signIn(token) ?: return inviteAgain("invite.replaced", null, model, response)
        return startOnThisDevice(session, null, request, response)
    }

    private fun startOnThisDevice(session: NewSession, to: String?, request: HttpServletRequest, response: HttpServletResponse): Any {
        request.deviceToken(settings)?.let(sessions::end)
        if (session.person.language == null) {
            request.languageOfDevice()?.let { people.rememberLanguage(session.person, it) }
        }
        response.setDeviceCookie(session.token, session.duration, settings)
        return goTo(safeReturnAddress(to))
    }

    private fun inviteAgain(problem: String, to: String?, model: Model, response: HttpServletResponse): String {
        response.status = HttpStatus.NOT_FOUND.value()
        model.addAttribute("problem", problem)
        model.addAttribute("to", safeReturnAddress(to))
        return "invite"
    }
}
