package be.jonathancasters.boardgames.web

import be.jonathancasters.boardgames.AppSettings
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import java.time.Duration
import org.springframework.http.HttpHeaders
import org.springframework.http.ResponseCookie
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam

enum class Look { LIGHT, DARK }

/** How the shelf looks: with boxes, or as a list to browse quickly. */
enum class ShelfView { BOXES, LIST }

private const val LOOK_COOKIE = "boardgames_look"
private const val SHELF_COOKIE = "boardgames_shelf"

/** Null until someone switches. The app then follows the phone or computer. */
fun HttpServletRequest.look(): Look? =
    Look.entries.find { look -> cookies?.any { it.name == LOOK_COOKIE && it.value == look.name } == true }

fun HttpServletRequest.shelfView(): ShelfView =
    ShelfView.entries.find { view -> cookies?.any { it.name == SHELF_COOKIE && it.value == view.name } == true } ?: ShelfView.BOXES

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

    @PostMapping("/shelf")
    fun chooseShelf(@RequestParam view: ShelfView, @RequestParam to: String?, response: HttpServletResponse): Any {
        response.rememberOnDevice(SHELF_COOKIE, view.name, settings)
        return goTo(safeReturnAddress(to))
    }
}
