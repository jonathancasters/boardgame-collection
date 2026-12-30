package be.jonathancasters.boardgames

import arrow.core.raise.Raise
import arrow.core.raise.ensureNotNull
import java.text.Normalizer

private val controlCharacters = Regex("[\\p{Cc}&&[^\\r\\n\\t]]")
private val invisible = Regex("\\p{Cf}")
private val accents = Regex("\\p{M}")
private val lineEnds = Regex("\\r\\n?")
private val whitespace = Regex("\\s+")

/** One line of typed text, without invisible characters that make equal names look different. */
fun String.cleanLine(): String = cleanText().replace(invisible, "").replace(whitespace, " ").trim()

/** The same for "Orléans" and "orleans". */
fun String.forSearch(): String = Normalizer.normalize(cleanLine(), Normalizer.Form.NFD).replace(accents, "").lowercase()

fun String.cleanText(): String =
    Normalizer.normalize(this, Normalizer.Form.NFC).replace(controlCharacters, "").replace(lineEnds, "\n").trim()

/** Nothing typed is fine, but something wrong is a problem. */
fun <P, T : Any> Raise<P>.optional(typed: String, problem: P, parse: (String) -> T?): T? =
    typed.trim().ifEmpty { null }?.let { ensureNotNull(parse(it)) { problem } }
