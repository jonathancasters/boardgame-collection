package be.jonathancasters.boardgames.notifications

import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPair
import java.security.Signature
import java.security.interfaces.ECPublicKey
import java.security.spec.ECPrivateKeySpec
import java.security.spec.ECPoint
import java.security.spec.ECPublicKeySpec
import java.time.Instant
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WebPushTest {
    private fun bytes(text: String): ByteArray = Base64.getUrlDecoder().decode(text)

    private val curve = (newKeys().public as ECPublicKey).params

    private fun keysOf(private: String, public: String): KeyPair = KeyFactory.getInstance("EC").run {
        val point = bytes(public)
        val (x, y) = BigInteger(1, point.copyOfRange(1, 33)) to BigInteger(1, point.copyOfRange(33, 65))
        KeyPair(generatePublic(ECPublicKeySpec(ECPoint(x, y), curve)), generatePrivate(ECPrivateKeySpec(BigInteger(1, bytes(private)), curve)))
    }

    private val key = "BCVxsr7N_eNgVRqvHtD0zTZsEc6-VV-JvLexhqUzORcxaOzi6-AYWXvTBHm4bjyPjs7Vd8pZGH6SRpkNtoIAiw4"
    private val secret = "BTBZMqHH6r4Tts7J_aSIgg"

    /** https://www.rfc-editor.org/rfc/rfc8291#appendix-A */
    @Test
    fun `encrypts the example of the standard the same way`() {
        val sender = keysOf("yfWPiYE-n46HLnH0KqZOF1fJJU3MYrct3AELtAQ-oRw", "BP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A8")
        val locked = encrypt("When I grow up, I want to be a watermelon".toByteArray(), PushAddress.of("https://push.example.net", key, secret)!!, sender, bytes("DGv6ra1nlYgDCS1FRnbzlw"))
        assertEquals(
            "DGv6ra1nlYgDCS1FRnbzlwAAEABBBP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A_yl95bQpu6cVPTpK4Mqgkf1CXztLVBSt2Ks3oZwbuwXPXLWyouBWLVWGNWQexSgSxsj_Qulcy4a-fN",
            asText(locked),
        )
    }

    @Test
    fun `refuses keys that no browser gives`() {
        fun address(key: String, secret: String) = PushAddress.of("https://push.example.net", key, secret)
        assertNotNull(address(key, secret))
        assertNotNull(address("$key=", "$secret=="))
        val offTheCurve = key.dropLast(3) + "AAA"
        listOf("" to secret, key to "", key.drop(4) to secret, offTheCurve to secret, key to "AAAA", "not base64!" to secret).forEach { (key, secret) -> assertNull(address(key, secret), "$key $secret") }
    }

    @Test
    fun `every key has the same size`() {
        // One in 128 has a number that starts with a zero
        repeat(600) { assertEquals(65, newKeys().publicPoint().size) }
    }

    @Test
    fun `signs for one service, for twelve hours`() {
        val sender = newKeys()
        val header = signatureFor("https://push.example.net", "https://games.example.com", sender, Instant.parse("2027-01-10T19:00:00Z"))
        val (token, publicKey) = Regex("vapid t=(\\S+), k=(\\S+)").matchEntire(header)!!.destructured
        assertEquals(asText(sender.publicPoint()), publicKey)
        val (head, claims, signature) = token.split(".")
        assertEquals("""{"typ":"JWT","alg":"ES256"}""", String(bytes(head)))
        assertEquals("""{"aud":"https://push.example.net","exp":1799650800,"sub":"https://games.example.com"}""", String(bytes(claims)))
        assertTrue(Signature.getInstance("SHA256withECDSAinP1363Format").run { initVerify(sender.public); update("$head.$claims".toByteArray()); verify(bytes(signature)) })
    }
}
