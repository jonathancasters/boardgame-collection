package be.jonathancasters.boardgames.access

import be.jonathancasters.boardgames.AppSettings
import jakarta.servlet.http.HttpServletRequest
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter
import org.springframework.security.web.csrf.CookieCsrfTokenRepository
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy
import org.springframework.web.util.UriComponentsBuilder
import java.time.Clock
import java.time.Duration

/** Files without any collection information, plus the health check. */
val openFiles = arrayOf("/css/**", "/js/**", "/fonts/**", "/icons/**", "/img/**", "/actuator/health")

/** The only pages a visitor can open. */
val openPages = arrayOf("/login", "/invite", "/i/*", "/error")

/** Pages for the owner. Everything not listed here or above is for the owner and friends. */
val ownerPages = arrayOf("/people/**")

@Configuration
class SecurityConfig {

    @Bean
    fun loginLimiter(clock: Clock) = LoginLimiter(clock)

    /** Stops Spring Boot from creating a default user. People sign in through [Sessions]. */
    @Bean
    fun noDefaultUser() = UserDetailsService { throw UsernameNotFoundException("Not used") }

    @Bean
    fun securityFilterChain(http: HttpSecurity, sessions: Sessions, settings: AppSettings): SecurityFilterChain {
        val csrfTokens = CookieCsrfTokenRepository().apply {
            setCookieCustomizer { it.secure(settings.usesHttps).sameSite("Lax").maxAge(Duration.ofDays(365)) }
        }
        return http
            .csrf { it.csrfTokenRepository(csrfTokens) }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .requestCache { it.disable() }
            .formLogin { it.disable() }
            .httpBasic { it.disable() }
            .logout { it.disable() }
            .addFilterBefore(DeviceSignIn(sessions, settings), AnonymousAuthenticationFilter::class.java)
            .authorizeHttpRequests {
                it.requestMatchers(*openFiles).permitAll()
                it.requestMatchers(*openPages).permitAll()
                it.requestMatchers(*ownerPages).hasRole(OWNER_ROLE)
                it.anyRequest().hasAnyRole(OWNER_ROLE, FRIEND_ROLE)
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
                    it.policyDirectives("default-src 'self'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'")
                }
            }
            .build()
    }

    private fun invitePageFor(request: HttpServletRequest): String {
        val address = request.requestURI + (request.queryString?.let { "?$it" } ?: "")
        val to = if (request.method == HttpMethod.GET.name()) safeReturnAddress(address) else "/"
        return UriComponentsBuilder.fromPath("/invite").queryParam("to", "{to}").encode().buildAndExpand(to).toUriString()
    }
}
