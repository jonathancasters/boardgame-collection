package be.jonathancasters.boardgames

import java.text.Normalizer

private val invisible = Regex("[\\p{Cc}\\p{Cf}&&[^\\r\\n\\t]]")
private val lineEnds = Regex("\\r\\n?")
private val whitespace = Regex("\\s+")

/** One line of typed text, without invisible characters that make equal names look different. */
fun String.cleanLine(): String = cleanText().replace(whitespace, " ")

fun String.cleanText(): String =
    Normalizer.normalize(this, Normalizer.Form.NFC).replace(invisible, "").replace(lineEnds, "\n").trim()
