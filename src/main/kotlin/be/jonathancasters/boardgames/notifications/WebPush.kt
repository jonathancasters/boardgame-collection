package be.jonathancasters.boardgames.notifications

import java.math.BigInteger
import java.net.URI
import java.security.AlgorithmParameters
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.SecureRandom
import java.security.Signature
import java.security.interfaces.ECPublicKey
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECParameterSpec
import java.security.spec.ECPoint
import java.security.spec.ECPublicKeySpec
import java.time.Duration
import java.time.Instant
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private const val CURVE = "secp256r1"
private const val NUMBER_SIZE = 32
private const val POINT_SIZE = 1 + 2 * NUMBER_SIZE
private const val SECRET_SIZE = 16
private const val SALT_SIZE = 16
private const val RECORD_SIZE = 4096
private val SIGNATURE_LASTS = Duration.ofHours(12)

private val curve = AlgorithmParameters.getInstance("EC").apply { init(ECGenParameterSpec(CURVE)) }.getParameterSpec(ECParameterSpec::class.java)

/** Where the browser of a device receives messages, and what it needs to read them. */
class PushAddress private constructor(val url: String, val key: ByteArray, val secret: ByteArray) {
    val service: String get() = URI(url).let { "${it.scheme}://${it.rawAuthority}" }

    companion object {
        /** Null when the keys are not what a browser gives. */
        fun of(url: String, key: String, secret: String): PushAddress? = runCatching {
            // A key that is not on the curve is refused here, and not when there is something to tell
            PushAddress(url, fromText(key), fromText(secret)).takeIf { it.secret.size == SECRET_SIZE }?.also { encrypt(byteArrayOf(), it) }
        }.getOrNull()

        fun of(url: String, key: ByteArray, secret: ByteArray) = PushAddress(url, key, secret)
    }
}

fun newKeys(): KeyPair = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec(CURVE)) }.generateKeyPair()

fun asText(bytes: ByteArray): String = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

private fun fromText(text: String): ByteArray = Base64.getUrlDecoder().decode(text.trimEnd('='))

/** As browsers write a public key. */
fun KeyPair.publicPoint(): ByteArray = (public as ECPublicKey).w.let { byteArrayOf(4) + it.affineX.toNumber() + it.affineY.toNumber() }

private fun BigInteger.toNumber(): ByteArray = toByteArray().let { if (it.size > NUMBER_SIZE) it.copyOfRange(it.size - NUMBER_SIZE, it.size) else ByteArray(NUMBER_SIZE - it.size) + it }

private fun publicKeyAt(point: ByteArray): ECPublicKey {
    require(point.size == POINT_SIZE && point[0] == 4.toByte())
    fun number(from: Int) = BigInteger(1, point.copyOfRange(from, from + NUMBER_SIZE))
    return KeyFactory.getInstance("EC").generatePublic(ECPublicKeySpec(ECPoint(number(1), number(1 + NUMBER_SIZE)), curve)) as ECPublicKey
}

/** Only this device can read it, and not the service that brings it. See https://www.rfc-editor.org/rfc/rfc8291 */
fun encrypt(message: ByteArray, to: PushAddress, once: KeyPair = newKeys(), salt: ByteArray = ByteArray(SALT_SIZE).also(SecureRandom()::nextBytes)): ByteArray {
    val shared = KeyAgreement.getInstance("ECDH").run { init(once.private); doPhase(publicKeyAt(to.key), true); generateSecret() }
    val sender = once.publicPoint()
    val input = derive(to.secret, shared, "WebPush: info".toByteArray() + 0 + to.key + sender)
    val contentKey = derive(salt, input, "Content-Encoding: aes128gcm".toByteArray() + 0).copyOf(16)
    val nonce = derive(salt, input, "Content-Encoding: nonce".toByteArray() + 0).copyOf(12)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, SecretKeySpec(contentKey, "AES"), GCMParameterSpec(128, nonce)) }
    val head = salt + BigInteger.valueOf(RECORD_SIZE.toLong()).toByteArray().let { ByteArray(4 - it.size) + it } + sender.size.toByte() + sender
    // The 2 says that nothing follows
    return head + cipher.doFinal(message + 2)
}

/** HKDF, for at most 32 bytes. */
private fun derive(salt: ByteArray, input: ByteArray, purpose: ByteArray): ByteArray = hmac(hmac(salt, input), purpose + 1)

private fun hmac(key: ByteArray, input: ByteArray): ByteArray = Mac.getInstance("HmacSHA256").run { init(SecretKeySpec(key, "HmacSHA256")); doFinal(input) }

/** Says who sends it, so the service can complain to somebody. See https://www.rfc-editor.org/rfc/rfc8292 */
fun signatureFor(service: String, website: String, sender: KeyPair, now: Instant): String {
    val head = """{"typ":"JWT","alg":"ES256"}"""
    val claims = """{"aud":"$service","exp":${(now + SIGNATURE_LASTS).epochSecond},"sub":"$website"}"""
    val text = asText(head.toByteArray()) + "." + asText(claims.toByteArray())
    val signature = Signature.getInstance("SHA256withECDSAinP1363Format").run { initSign(sender.private); update(text.toByteArray()); sign() }
    return "vapid t=$text.${asText(signature)}, k=${asText(sender.publicPoint())}"
}
