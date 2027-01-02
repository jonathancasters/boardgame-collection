package be.jonathancasters.boardgames.access

import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.CAMPAIGN_PICTURES
import be.jonathancasters.boardgames.web.safeReturnAddress
import jakarta.servlet.http.HttpServletRequest
import java.net.URI
import java.time.Duration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.session.NullAuthenticatedSessionStrategy
import org.springframework.security.web.csrf.CookieCsrfTokenRepository
import org.springframework.security.web.csrf.CsrfFilter
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy
import org.springframework.web.util.UriComponentsBuilder

val openFiles = arrayOf("/css/**", "/js/**", "/fonts/**", "/icons/**", "/img/**", "/actuator/health")

val openPages = arrayOf("/login", "/invite", "/i/*", "/error", "/language", "/look", "/app.webmanifest", "/worker.js")

/** Everything that is not listed here or above is only for the owner. */
val friendPages: Map<HttpMethod, Array<String>> = mapOf(
    HttpMethod.GET to arrayOf(
        "/",
        "/games/{id:\\d+}",
        "/g/*",
        "/tour",
        "/statistics",
        "/mechanics",
        "/privacy",
        "/plays/{id:\\d+}/photo",
        "/games/{id:\\d+}/cover",
        "/nights",
        "/nights/{id:\\d+}",
        "/nights/{id:\\d+}/brought/suggestions",
        "/nights/{id:\\d+}/games/{game:\\d+}/cover",
        "/tips",
        "/gifts",
        "/notifications",
    ),
    HttpMethod.POST to arrayOf(
        "/logout",
        "/shelf",
        "/tour/done",
        "/games/{id:\\d+}/rating",
        "/games/{id:\\d+}/rating/remove",
        "/games/{id:\\d+}/interest",
        "/games/{id:\\d+}/interest/remove",
        "/nights/{id:\\d+}/answer",
        "/nights/{id:\\d+}/games/{game:\\d+}/vote",
        "/nights/{id:\\d+}/brought",
        "/nights/{id:\\d+}/brought/{game:\\d+}/remove",
        "/tips",
        "/tips/{id:\\d+}/withdraw",
        "/gifts/wishes/{id:\\d+}",
        "/gifts/{id:\\d+}/leave",
        "/notifications",
        "/notifications/topics",
        "/notifications/test",
        "/notifications/off",
    ),
)

@Configuration
class SecurityConfig {

    /** Without this, Spring Boot creates a default user. */
    @Bean
    fun noDefaultUser() = UserDetailsService { throw UsernameNotFoundException("Not used") }

    @Bean
    fun securityFilterChain(http: HttpSecurity, sessions: Sessions, settings: AppSettings): SecurityFilterChain {
        val csrfTokens = CookieCsrfTokenRepository().apply {
            setCookieName(settings.cookieName("boardgames_form"))
            setCookiePath("/")
            setCookieCustomizer { it.secure(settings.usesHttps).sameSite("Lax").maxAge(Duration.ofDays(365)) }
        }
        return http
            // By default every request gets a new token, and then forms that are already open stop working
            .csrf { it.csrfTokenRepository(csrfTokens).sessionAuthenticationStrategy(NullAuthenticatedSessionStrategy()) }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .requestCache { it.disable() }
            .formLogin { it.disable() }
            .httpBasic { it.disable() }
            .logout { it.disable() }
            .addFilterBefore(DeviceSignIn(sessions, settings), CsrfFilter::class.java)
            .authorizeHttpRequests {
                it.requestMatchers(*openFiles).permitAll()
                it.requestMatchers(*openPages).permitAll()
                friendPages.forEach { (method, pages) ->
                    it.requestMatchers(method, *pages).hasAnyRole(OWNER_ROLE, FRIEND_ROLE)
                }
                it.anyRequest().hasRole(OWNER_ROLE)
            }
            .exceptionHandling {
                it.authenticationEntryPoint { request, response, _ ->
                    val invitePage = invitePageFor(request)
                    if (request.getHeader("HX-Request") != null) {
                        // Without this, HTMX would show the invite page inside a part of the current page
                        response.setHeader("HX-Redirect", invitePage)
                    } else {
                        response.sendRedirect(invitePage)
                    }
                }
            }
            .headers { headers ->
                headers.referrerPolicy { it.policy(ReferrerPolicy.NO_REFERRER) }
                headers.contentSecurityPolicy {
                    it.policyDirectives("default-src 'self'; img-src 'self' $CAMPAIGN_PICTURES; frame-ancestors 'none'; base-uri 'self'; form-action 'self'")
                }
            }
            .build()
    }

    private fun invitePageFor(request: HttpServletRequest): String {
        // HTMX asks for a part of a page, and that is no place to come back to
        val page = request.getHeader("HX-Current-URL")?.let { runCatching { URI(it).run { rawPath + (rawQuery?.let { query -> "?$query" } ?: "") } }.getOrNull() }
        val address = page ?: (request.requestURI + (request.queryString?.let { "?$it" } ?: ""))
        val to = if (request.method == HttpMethod.GET.name()) safeReturnAddress(address) else "/"
        return UriComponentsBuilder.fromPath("/invite").queryParam("to", "{to}").encode().buildAndExpand(to).toUriString()
    }
}
