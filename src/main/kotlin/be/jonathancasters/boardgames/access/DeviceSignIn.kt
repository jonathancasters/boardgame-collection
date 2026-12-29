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
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher
import org.springframework.web.filter.OncePerRequestFilter
import java.time.Duration

const val DEVICE_COOKIE = "boardgames_device"
const val OWNER_ROLE = "OWNER"
const val FRIEND_ROLE = "FRIEND"

private const val SIGNED_IN_PERSON = "signedInPerson"

var HttpServletRequest.person: Person?
    get() = getAttribute(SIGNED_IN_PERSON) as Person?
    private set(value) = setAttribute(SIGNED_IN_PERSON, value)

fun HttpServletRequest.deviceToken(): String? = cookies?.firstOrNull { it.name == DEVICE_COOKIE }?.value

class DeviceSignIn(private val sessions: Sessions, private val settings: AppSettings) : OncePerRequestFilter() {
    private val openFileMatchers = openFiles.map(PathPatternRequestMatcher.withDefaults()::matcher)

    // The health check must also answer when the database is down
    override fun shouldNotFilter(request: HttpServletRequest): Boolean =
        openFileMatchers.any { it.matches(request) }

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

fun HttpServletResponse.setDeviceCookie(token: String, duration: Duration, secure: Boolean) {
    val cookie = ResponseCookie.from(DEVICE_COOKIE, token)
        .path("/").httpOnly(true).secure(secure).sameSite("Lax").maxAge(duration).build()
    addHeader(HttpHeaders.SET_COOKIE, cookie.toString())
}
