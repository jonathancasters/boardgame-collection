package be.jonathancasters.boardgames.access

import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.people.Person
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders
import org.springframework.http.ResponseCookie
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.filter.OncePerRequestFilter
import java.time.Duration

const val DEVICE_COOKIE = "boardgames_device"
const val OWNER_ROLE = "OWNER"
const val FRIEND_ROLE = "FRIEND"

private const val SIGNED_IN_PERSON = "signedInPerson"

/** The person using this device, or null for a visitor. */
var HttpServletRequest.person: Person?
    get() = getAttribute(SIGNED_IN_PERSON) as Person?
    private set(value) = setAttribute(SIGNED_IN_PERSON, value)

fun HttpServletRequest.deviceToken(): String? = cookies?.firstOrNull { it.name == DEVICE_COOKIE }?.value

/** Recognises people by the cookie on their device, and renews it when they visit. */
class DeviceSignIn(private val sessions: Sessions, private val settings: AppSettings) : OncePerRequestFilter() {

    // Pictures and styles need no person, and the health check must also answer when the database is down
    override fun shouldNotFilter(request: HttpServletRequest): Boolean =
        openFiles.any { request.requestURI.startsWith(it.removeSuffix("**")) }

    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        val token = request.deviceToken()
        val person = token?.let(sessions::personFor)
        if (token != null && person != null) {
            request.person = person
            SecurityContextHolder.getContext().authentication = UsernamePasswordAuthenticationToken.authenticated(
                person,
                null,
                listOf(SimpleGrantedAuthority("ROLE_" + if (person.isOwner) OWNER_ROLE else FRIEND_ROLE)),
            )
            if (sessions.renew(token, person)) {
                response.setDeviceCookie(token, person.sessionDuration, settings.usesHttps)
            }
        }
        chain.doFilter(request, response)
    }
}

/** Sets the cookie that keeps a device signed in. A duration of zero removes it. */
fun HttpServletResponse.setDeviceCookie(token: String, duration: Duration, secure: Boolean) {
    val cookie = ResponseCookie.from(DEVICE_COOKIE, token)
        .path("/").httpOnly(true).secure(secure).sameSite("Lax").maxAge(duration).build()
    addHeader(HttpHeaders.SET_COOKIE, cookie.toString())
}
