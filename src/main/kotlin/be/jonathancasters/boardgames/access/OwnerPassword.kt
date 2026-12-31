package be.jonathancasters.boardgames.access

import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.people.People
import org.slf4j.LoggerFactory
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Component

/** The password itself is in the settings. The database only holds what is needed to see that it changed. */
@Component
class OwnerPassword(private val db: JdbcClient, private val people: People, private val sessions: Sessions, private val settings: AppSettings) {
    private val hashes = BCryptPasswordEncoder()

    @EventListener(ApplicationReadyEvent::class)
    fun compareWithLastTime() = compareWithLastTime(settings.owner.password)

    /** Whoever still has a device from before a new password is signed out. */
    fun compareWithLastTime(password: String) {
        val owner = people.owner()
        // BCrypt only looks at the first 72 characters
        val shortened = sha256(password)
        val before = db.sql("select password_hash from people where id = :owner").param("owner", owner.id).query(String::class.java).list().firstOrNull()
        if (before != null && hashes.matches(shortened, before)) return
        if (before != null) {
            sessions.endAllOf(owner)
            LoggerFactory.getLogger(javaClass).info("The password of the owner changed, so all devices of the owner are signed out")
        }
        db.sql("update people set password_hash = :hash where id = :owner").param("hash", hashes.encode(shortened)).param("owner", owner.id).update()
    }
}
