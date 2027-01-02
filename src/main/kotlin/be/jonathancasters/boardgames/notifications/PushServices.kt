package be.jonathancasters.boardgames.notifications

import be.jonathancasters.boardgames.AppSettings
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse.BodyHandlers
import java.time.Clock
import java.time.Duration

enum class Delivery { ACCEPTED, DEVICE_GONE, FAILED }

/** The makers of browsers each have a service that brings messages to a device. */
@Component
class PushServices(private val settings: AppSettings, private val sender: PushSender, private val clock: Clock) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build()

    /** A browser says where its messages go. Without this check, a friend could let the server call anything. */
    fun accepts(url: String): Boolean {
        val address = runCatching { URI(url) }.getOrNull()?.takeIf { it.host != null && '@' !in it.rawAuthority } ?: return false
        val service = "${address.scheme}://${address.rawAuthority}".lowercase()
        return settings.push.services.any { known ->
            val (scheme, host) = known.split("://")
            if (host.startsWith("*")) service.startsWith("$scheme://") && service.endsWith(host.drop(1)) else service == known
        }.also { if (!it) log.info("Notifications through {} are not possible", address.host) }
    }

    fun send(message: ByteArray, to: PushAddress): Delivery = try {
        val request = HttpRequest.newBuilder(URI(to.url)).timeout(Duration.ofSeconds(10))
            .header("Authorization", signatureFor(to.service, settings.publicUrl, sender.keys, clock.instant()))
            .header("Content-Encoding", "aes128gcm").header("Content-Type", "application/octet-stream")
            .header("TTL", "${KEPT_FOR.seconds}").header("Urgency", "high")
            .POST(BodyPublishers.ofByteArray(encrypt(message, to))).build()
        when (val status = client.send(request, BodyHandlers.discarding()).statusCode()) {
            in 200..299 -> Delivery.ACCEPTED
            404, 410 -> Delivery.DEVICE_GONE
            else -> Delivery.FAILED.also { log.warn("{} refused a notification: {}", to.service, status) }
        }
    } catch (problem: IOException) {
        Delivery.FAILED.also { log.info("No answer from {}: {}", to.service, problem.toString()) }
    }

    private companion object {
        /** For a phone that is off. */
        val KEPT_FOR: Duration = Duration.ofDays(3)
    }
}
