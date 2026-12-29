package be.jonathancasters.boardgames

import java.text.Normalizer

private val invisible = Regex("[\\p{Cc}\\p{Cf}&&[^\\r\\n\\t]]")
private val whitespace = Regex("\\s+")

/** One line of typed text, without invisible characters that make equal names look different. */
fun String.cleanLine(): String =
    Normalizer.normalize(this, Normalizer.Form.NFC).replace(invisible, "").replace(whitespace, " ").trim()
