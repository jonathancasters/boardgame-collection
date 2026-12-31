package be.jonathancasters.boardgames.access

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.people.People
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.security.MessageDigest
import java.time.Clock

enum class LoginProblem { REFUSED, WRONG }

@Service
class OwnerLogin(
    private val people: People,
    private val sessions: Sessions,
    private val settings: AppSettings,
    clock: Clock,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val limiter = LoginLimiter(clock)

    fun signIn(visitor: String, username: String, password: String): Either<LoginProblem, NewSession> = either {
        ensure(!limiter.isRefused(visitor)) { LoginProblem.REFUSED }
        ensure(isOwner(username, password)) {
            log.warn("Wrong password for the owner, from {}", visitor)
            if (limiter.wrongPassword(visitor)) log.warn("No more attempts for a while from {}", visitor)
            LoginProblem.WRONG
        }
        limiter.signedIn(visitor)
        log.info("The owner signed in, from {}", visitor)
        sessions.start(people.owner())
    }

    private fun isOwner(username: String, password: String): Boolean {
        val rightName = sameText(username.trim(), settings.owner.username.trim())
        val rightPassword = sameText(password, settings.owner.password)
        return rightName && rightPassword
    }

    /** Takes equally long for every wrong answer. */
    private fun sameText(one: String, other: String): Boolean =
        MessageDigest.isEqual(sha256(one).toByteArray(), sha256(other).toByteArray())
}
