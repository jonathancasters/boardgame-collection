package be.jonathancasters.boardgames.notifications

import be.jonathancasters.boardgames.AppSettings
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse.BodyHandlers
import java.time.Clock
import java.time.Duration
import java.util.concurrent.TimeUnit

enum class Delivery { ACCEPTED, DEVICE_GONE, FAILED }

/** The makers of browsers each have a service that brings messages to a device. */
@Component
class PushServices(private val settings: AppSettings, private val sender: PushSender, private val clock: Clock) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build()

    /** A browser says where its messages go. Without this check, a friend could let the server call anything. */
    fun accepts(url: String): Boolean {
        val address = url.takeIf { it.length <= 2000 }?.let { runCatching { URI(it) }.getOrNull() }?.takeIf { it.host != null && '@' !in it.rawAuthority } ?: return false
        val service = "${address.scheme}://${address.rawAuthority}".lowercase()
        return settings.push.services.any { known ->
            val (scheme, host) = known.split("://")
            if (host.startsWith("*")) service.startsWith("$scheme://") && service.endsWith(host.drop(1)) else service == known
        }.also { if (!it) log.info("Notifications through {} are not possible", address.host) }
    }

    fun send(message: ByteArray, to: PushAddress, subject: String, keptFor: Duration): Delivery = try {
        val request = HttpRequest.newBuilder(URI(to.url))
            .header("Authorization", signatureFor(to.service, settings.publicUrl, sender.keys, clock.instant()))
            .header("Content-Encoding", "aes128gcm").header("Content-Type", "application/octet-stream")
            .header("TTL", "${keptFor.coerceIn(Duration.ZERO, LONGEST).seconds}").header("Urgency", "high")
            // While a phone is off, a later message about the same replaces the earlier one
            .header("Topic", subject)
            .POST(BodyPublishers.ofByteArray(encrypt(message, to))).build()
        val answer = client.sendAsync(request, BodyHandlers.discarding())
        // The timeout of a request stops counting when an answer begins
        val status = try { answer.get(10, TimeUnit.SECONDS).statusCode() } finally { answer.cancel(true) }
        when (status) {
            in 200..299 -> Delivery.ACCEPTED
            404, 410 -> Delivery.DEVICE_GONE
            else -> Delivery.FAILED.also { log.warn("{} refused a notification: {}", to.service, status) }
        }
    } catch (problem: Exception) {
        // Whatever is wrong with one device, the others still get theirs
        Delivery.FAILED.also { log.info("No answer from {}: {}", to.service, problem.toString()) }
    }

    private companion object {
        /** A service keeps nothing for more than four weeks. */
        val LONGEST: Duration = Duration.ofDays(28)
    }
}
