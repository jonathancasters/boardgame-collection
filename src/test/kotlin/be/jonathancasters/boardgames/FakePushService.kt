package be.jonathancasters.boardgames

import be.jonathancasters.boardgames.notifications.asText
import be.jonathancasters.boardgames.notifications.newKeys
import be.jonathancasters.boardgames.notifications.publicPoint
import com.sun.net.httpserver.HttpServer
import tools.jackson.databind.json.JsonMapper
import java.math.BigInteger
import java.net.InetAddress
import java.net.InetSocketAddress
import java.security.KeyFactory
import java.security.interfaces.ECPublicKey
import java.security.spec.ECPoint
import java.security.spec.ECPublicKeySpec
import java.util.concurrent.CopyOnWriteArrayList
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Takes messages for phones, like the services of Google and Apple. */
object FakePushService {
    class Arrived(val path: String, val headers: Map<String, String>, val body: ByteArray)

    val arrived = CopyOnWriteArrayList<Arrived>()
    var answer = 201

    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
        createContext("/") { request ->
            arrived += Arrived(request.requestURI.path, request.requestHeaders.entries.associate { it.key.lowercase() to it.value.first() }, request.requestBody.readBytes())
            request.sendResponseHeaders(answer, -1)
            request.close()
        }
        start()
    }

    val address = "http://localhost:${server.address.port}"

    fun reset() {
        arrived.clear()
        answer = 201
    }
}

/** The side of the browser: an address, and the keys to read what arrives there. */
class FakePhone(name: String) {
    private val keys = newKeys()
    private val secret = ByteArray(16) { it.toByte() }
    private val path = "/$name"

    val address = FakePushService.address + path
    val subscription = arrayOf("address" to address, "key" to asText(keys.publicPoint()), "secret" to asText(secret))

    /** The title and the text of every notification. */
    val shown: List<String> get() = messages.map { "${it["title"]}: ${it["text"]}" }

    val messages: List<Map<*, *>> get() = FakePushService.arrived.filter { it.path == path }.map { JsonMapper().readValue(read(it.body), Map::class.java) }

    /** Written apart from the app, so a mistake there is not repeated here. */
    private fun read(body: ByteArray): ByteArray {
        val (salt, sender) = body.copyOfRange(0, 16) to body.copyOfRange(21, 21 + body[20])
        val point = ECPoint(BigInteger(1, sender.copyOfRange(1, 33)), BigInteger(1, sender.copyOfRange(33, 65)))
        val senderKey = KeyFactory.getInstance("EC").generatePublic(ECPublicKeySpec(point, (keys.public as ECPublicKey).params))
        val shared = KeyAgreement.getInstance("ECDH").run { init(keys.private); doPhase(senderKey, true); generateSecret() }
        fun hmac(key: ByteArray, vararg parts: ByteArray) = Mac.getInstance("HmacSHA256").run { init(SecretKeySpec(key, "x")); parts.forEach(::update); doFinal() }
        val input = hmac(hmac(secret, shared), "WebPush: info\u0000".toByteArray(), keys.publicPoint(), sender, byteArrayOf(1))
        val locked = hmac(salt, input)
        val key = hmac(locked, "Content-Encoding: aes128gcm\u0000\u0001".toByteArray()).copyOf(16)
        val nonce = hmac(locked, "Content-Encoding: nonce\u0000\u0001".toByteArray()).copyOf(12)
        val text = Cipher.getInstance("AES/GCM/NoPadding").run { init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce)); doFinal(body, 21 + body[20], body.size - 21 - body[20]) }
        return text.copyOf(text.size - 1)
    }
}
