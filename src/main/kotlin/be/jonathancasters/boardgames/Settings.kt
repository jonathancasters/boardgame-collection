package be.jonathancasters.boardgames

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("app")
data class AppSettings(
    val publicUrl: String,
    /** True when every request arrives through the Cloudflare Tunnel, so Cloudflare's headers can be trusted. */
    val behindTunnel: Boolean,
    val owner: Owner,
) {
    data class Owner(val username: String, val password: String, val name: String)

    val usesHttps get() = publicUrl.startsWith("https://")
}

const val MIN_PASSWORD_LENGTH = 14

private val requiredSettings = mapOf(
    "spring.datasource.password" to "DB_PASSWORD",
    "app.owner.username" to "OWNER_USERNAME",
    "app.owner.password" to "OWNER_PASSWORD",
    "app.owner.name" to "OWNER_NAME",
)

/** Stops the start with the name of the setting, instead of a stack trace about something further on. */
fun checkSettings(setting: (String) -> String?) {
    val missing = requiredSettings.filterKeys { setting(it).isNullOrBlank() }.values
    check(missing.isEmpty()) { "Missing settings: ${missing.joinToString()}. Set them in .env, see .env.example." }
    check(setting("app.owner.password")!!.length >= MIN_PASSWORD_LENGTH) {
        "OWNER_PASSWORD needs at least $MIN_PASSWORD_LENGTH characters."
    }
}
