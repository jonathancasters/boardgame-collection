package be.jonathancasters.boardgames.access

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

private val random = SecureRandom()
private const val TOKEN_BYTES = 32
private val token = Regex("[A-Za-z0-9_-]{43}")
private val tokenInLink = Regex("/i/([A-Za-z0-9_-]{43})(?![A-Za-z0-9_-])")

fun newToken(): String =
    Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(TOKEN_BYTES).also(random::nextBytes))

fun sha256(text: String): String =
    MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

/** Finds the token in whatever a friend pastes: a link, a whole chat message, or only the token. */
fun tokenFromPastedText(text: String): String? =
    tokenInLink.find(text)?.groupValues?.get(1) ?: text.trim().takeIf(token::matches)
