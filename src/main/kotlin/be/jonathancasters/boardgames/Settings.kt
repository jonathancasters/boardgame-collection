package be.jonathancasters.boardgames

import be.jonathancasters.boardgames.people.PersonName
import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.LocalDate

@ConfigurationProperties("app")
data class AppSettings(
    val publicUrl: String,
    val behindTunnel: Boolean,
    val playsCountFrom: LocalDate,
    val owner: OwnerSettings,
) {
    val usesHttps get() = publicUrl.startsWith("https://")

    fun linkTo(path: String) = publicUrl.trimEnd('/') + path
}

data class OwnerSettings(val username: String, val password: String, val name: String)

private const val MIN_PASSWORD_LENGTH = 14

fun problemsIn(settings: Map<String, String>): List<String> = buildList {
    listOf("DB_PASSWORD", "OWNER_USERNAME", "OWNER_PASSWORD", "OWNER_NAME").forEach { name ->
        val value = settings[name].orEmpty()
        if (value.isBlank()) add("$name is missing, see .env.example")
        // Spring would try to fill this in, and print the whole password when that fails
        if ("\${" in value) add("$name cannot contain \${")
    }
    val password = settings["OWNER_PASSWORD"].orEmpty()
    if (password.isNotBlank() && password.length < MIN_PASSWORD_LENGTH) {
        add("OWNER_PASSWORD needs at least $MIN_PASSWORD_LENGTH characters")
    }
    settings["OWNER_NAME"]?.takeIf { it.isNotBlank() }?.let(PersonName::of)?.onLeft { add("OWNER_NAME cannot be used: $it") }
}
