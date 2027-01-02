package be.jonathancasters.boardgames

import be.jonathancasters.boardgames.people.PersonName
import org.springframework.boot.context.properties.ConfigurationProperties
import java.io.File
import java.net.URI
import java.time.Duration
import java.time.LocalDate

@ConfigurationProperties("app")
data class AppSettings(
    val publicUrl: String,
    val behindProxy: Boolean,
    /** In which the proxy puts the address of the visitor. */
    val visitorHeader: String,
    val playsCountFrom: LocalDate,
    val gamefoundUrl: String,
    val bggUrl: String,
    val bggPicturesUrl: String,
    val bggToken: String,
    /** Before asking a busy BoardGameGeek again. */
    val bggPause: Duration,
    val bggTimeout: Duration,
    val deepl: DeepLSettings,
    val push: PushSettings,
    val owner: OwnerSettings,
) {
    val usesHttps get() = publicUrl.startsWith("https://")

    /** Printed addresses must keep working, so an IP address or a name that only exists at home is not enough. */
    val hasLastingAddress: Boolean get() {
        val ending = URI(publicUrl).host.orEmpty().lowercase().trimEnd('.').substringAfterLast('.', "")
        return usesHttps && ending.any { it.isLetter() } && ending !in endingsAtHome
    }

    fun linkTo(path: String) = publicUrl.trimEnd('/') + path
}

/** The only other website that a page loads something from. */
const val CAMPAIGN_PICTURES = "https://imgcdn.gamefound.com"

private val endingsAtHome = setOf("local", "localhost", "lan", "home", "internal", "arpa", "box")

data class PushSettings(/** Where messages to browsers may go. */ val services: List<String>, /** Between asking for a test and sending it. */ val testDelay: Duration, /** For who changes their mind. */ val answerDelay: Duration)

data class DeepLSettings(val key: String, val urls: List<String>, val timeout: Duration)

data class OwnerSettings(val username: String, val password: String, val name: String)

private const val MIN_PASSWORD_LENGTH = 14

/** Docker gives each secret to the app as a file with its name. */
fun secretsIn(folder: File): Map<String, String> =
    folder.listFiles { file -> file.canRead() && file.isFile }.orEmpty().associate { it.name to it.readText().trimEnd('\r', '\n') }

fun problemsIn(settings: Map<String, String>): List<String> = buildList {
    listOf("DB_PASSWORD", "OWNER_USERNAME", "OWNER_PASSWORD", "OWNER_NAME").forEach { name ->
        val value = settings[name].orEmpty()
        if (value.isBlank()) add("$name is missing, see " + if (name.endsWith("PASSWORD")) "server/secrets.sh" else ".env.example")
        // Spring would try to fill this in, and print the whole password when that fails
        if ("\${" in value) add("$name cannot contain \${")
    }
    val password = settings["OWNER_PASSWORD"].orEmpty()
    if (password.isNotBlank() && password.length < MIN_PASSWORD_LENGTH) {
        add("OWNER_PASSWORD needs at least $MIN_PASSWORD_LENGTH characters")
    }
    settings["PUBLIC_URL"]?.let { address ->
        val host = runCatching { URI(address).host }.getOrNull()
        if (host == null || !address.startsWith("http")) add("PUBLIC_URL is not a web address, like https://games.example.com")
    }
    settings["OWNER_NAME"]?.takeIf { it.isNotBlank() }?.let(PersonName::of)?.onLeft { add("OWNER_NAME cannot be used: $it") }
}
