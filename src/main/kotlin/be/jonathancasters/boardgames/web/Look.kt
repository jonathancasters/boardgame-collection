package be.jonathancasters.boardgames.web

import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.access.safeReturnAddress
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders
import org.springframework.http.ResponseCookie
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import java.time.Duration

enum class Look { LIGHT, DARK }

private const val LOOK_COOKIE = "boardgames_look"

/** Null until someone switches. The app then follows the phone or computer. */
fun HttpServletRequest.look(): Look? =
    Look.entries.find { look -> cookies?.any { it.name == LOOK_COOKIE && it.value == look.name } == true }

fun HttpServletResponse.rememberOnDevice(name: String, choice: String, settings: AppSettings) {
    val cookie = ResponseCookie.from(name, choice)
        .path("/").httpOnly(true).secure(settings.usesHttps).sameSite("Lax").maxAge(Duration.ofDays(365)).build()
    addHeader(HttpHeaders.SET_COOKIE, cookie.toString())
}

@Controller
class LookController(private val settings: AppSettings) {
    @PostMapping("/look")
    fun choose(@RequestParam look: Look, @RequestParam to: String?, response: HttpServletResponse): Any {
        response.rememberOnDevice(LOOK_COOKIE, look.name, settings)
        return goTo(safeReturnAddress(to))
    }
}
