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

const val OWNER_ROLE = "OWNER"
const val FRIEND_ROLE = "FRIEND"

private const val SIGNED_IN_PERSON = "signedInPerson"

var HttpServletRequest.person: Person?
    get() = getAttribute(SIGNED_IN_PERSON) as Person?
    private set(value) = setAttribute(SIGNED_IN_PERSON, value)

/** A browser only accepts this start of a name from this exact address over HTTPS, so another site on the same domain cannot plant a cookie. */
fun AppSettings.cookieName(name: String): String = if (usesHttps) "__Host-$name" else name

val AppSettings.deviceCookie: String get() = cookieName("boardgames_device")

fun HttpServletRequest.deviceToken(settings: AppSettings): String? = cookies?.firstOrNull { it.name == settings.deviceCookie }?.value

private val HttpServletRequest.bringsFile: Boolean get() = contentType.orEmpty().startsWith("multipart/", ignoreCase = true)

class DeviceSignIn(private val sessions: Sessions, private val settings: AppSettings) : OncePerRequestFilter() {
    private val openFileMatchers = openFiles.map(PathPatternRequestMatcher.withDefaults()::matcher)

    // The health check must also answer when the database is down
    override fun shouldNotFilter(request: HttpServletRequest): Boolean =
        openFileMatchers.any { it.matches(request) } && !request.bringsFile

    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        val token = request.deviceToken(settings)
        val person = token?.let(sessions::personFor)
        if (token != null && person != null) {
            request.person = person
            SecurityContextHolder.getContext().authentication = UsernamePasswordAuthenticationToken.authenticated(
                person,
                null,
                listOf(SimpleGrantedAuthority("ROLE_" + if (person.isOwner) OWNER_ROLE else FRIEND_ROLE)),
            )
            if (sessions.renew(token, person)) {
                response.setDeviceCookie(token, person.sessionDuration, settings)
            }
        }
        // Only the owner has a form with a photo. Anyone else could fill the disk, because a file is stored before it is checked.
        if (person?.isOwner != true && request.bringsFile) {
            // Not sendError, because the error page would read the file after all
            response.status = HttpServletResponse.SC_FORBIDDEN
        } else {
            chain.doFilter(request, response)
        }
    }
}

fun HttpServletResponse.setDeviceCookie(token: String, duration: Duration, settings: AppSettings) {
    val cookie = ResponseCookie.from(settings.deviceCookie, token)
        .path("/").httpOnly(true).secure(settings.usesHttps).sameSite("Lax").maxAge(duration).build()
    addHeader(HttpHeaders.SET_COOKIE, cookie.toString())
}
