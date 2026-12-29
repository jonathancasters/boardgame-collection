package be.jonathancasters.boardgames.access

import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.web.goTo
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import java.security.MessageDigest
import java.time.Duration

@Controller
class SignInController(
    private val people: People,
    private val invites: Invites,
    private val sessions: Sessions,
    private val limiter: LoginLimiter,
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
        val visitor = visitorKey(request.remoteAddr, request.getHeader("CF-Connecting-IP"), settings.behindTunnel)
        if (limiter.isRefused(visitor)) return loginAgain("login.refused", HttpStatus.TOO_MANY_REQUESTS, to, model, response)
        if (!isOwner(username, password)) {
            limiter.wrongPassword(visitor)
            return loginAgain("login.wrong", HttpStatus.UNAUTHORIZED, to, model, response)
        }
        limiter.signedIn(visitor)
        val owner = checkNotNull(people.owner()) { "The owner is added when the app starts" }
        startOnThisDevice(sessions.start(owner), request, response)
        return goTo(safeReturnAddress(to))
    }

    @PostMapping("/logout")
    fun logout(request: HttpServletRequest, response: HttpServletResponse): Any {
        request.deviceToken()?.let(sessions::end)
        response.setDeviceCookie("", Duration.ZERO, settings.usesHttps)
        return goTo("/invite")
    }

    @GetMapping("/invite")
    fun invitePage(@RequestParam to: String?, model: Model, request: HttpServletRequest): Any {
        if (request.person != null) return goTo(safeReturnAddress(to))
        model.addAttribute("to", safeReturnAddress(to))
        return "invite"
    }

    /** Pasting a link and pressing the button is already a clear choice, so this signs in without another question. */
    @PostMapping("/invite")
    fun pasteLink(
        @RequestParam link: String,
        @RequestParam to: String?,
        model: Model,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ): Any = signIn(tokenFromPastedText(link), to, "invite.pasted-wrong", model, request, response)

    /** Shows who the link is for. Only the button signs in, so chat apps that open the link change nothing. */
    @GetMapping("/i/{token}")
    fun openLink(@PathVariable token: String, model: Model, request: HttpServletRequest, response: HttpServletResponse): Any {
        val friend = invites.personFor(token) ?: return inviteAgain("invite.replaced", null, model, response)
        if (friend == request.person) return goTo("/")
        model.addAttribute("friend", friend)
        model.addAttribute("token", token)
        return "invite-confirm"
    }

    @PostMapping("/i/{token}")
    fun confirmLink(@PathVariable token: String, model: Model, request: HttpServletRequest, response: HttpServletResponse): Any =
        signIn(token, null, "invite.replaced", model, request, response)

    private fun signIn(
        token: String?,
        to: String?,
        problem: String,
        model: Model,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ): Any {
        val session = token?.let(invites::signIn) ?: return inviteAgain(problem, to, model, response)
        startOnThisDevice(session, request, response)
        return goTo(safeReturnAddress(to))
    }

    private fun startOnThisDevice(session: NewSession, request: HttpServletRequest, response: HttpServletResponse) {
        request.deviceToken()?.let(sessions::end)
        response.setDeviceCookie(session.token, session.duration, settings.usesHttps)
    }

    private fun loginAgain(problem: String, status: HttpStatus, to: String?, model: Model, response: HttpServletResponse): String {
        response.status = status.value()
        model.addAttribute("problem", problem)
        model.addAttribute("to", safeReturnAddress(to))
        return "login"
    }

    private fun inviteAgain(problem: String, to: String?, model: Model, response: HttpServletResponse): String {
        response.status = HttpStatus.NOT_FOUND.value()
        model.addAttribute("problem", problem)
        model.addAttribute("to", safeReturnAddress(to))
        return "invite"
    }

    private fun isOwner(username: String, password: String): Boolean {
        val rightName = sameText(username.trim(), settings.owner.username.trim())
        val rightPassword = sameText(password, settings.owner.password)
        return rightName && rightPassword
    }

    /** Takes equally long for every wrong answer, so the time gives nothing away. */
    private fun sameText(one: String, other: String): Boolean =
        MessageDigest.isEqual(sha256(one).toByteArray(), sha256(other).toByteArray())
}
