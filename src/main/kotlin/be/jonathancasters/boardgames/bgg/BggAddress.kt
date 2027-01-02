package be.jonathancasters.boardgames.bgg

fun bggAddress(bggId: Int, isExpansion: Boolean) = "https://boardgamegeek.com/${if (isExpansion) "boardgameexpansion" else "boardgame"}/$bggId"

private val gameAddress = Regex("boardgamegeek\\.com/boardgame(?:expansion)?/(\\d+)")

fun bggIdFrom(text: String): Int? =
    (gameAddress.find(text)?.groupValues?.get(1) ?: text).toIntOrNull()?.takeIf { it > 0 }

/** What an address on BoardGameGeek tells: its number and, without punctuation, its name. */
data class BggPage(val bggId: Int, val name: String) {
    companion object {
        private val address = Regex("^\\S*boardgamegeek\\.com/boardgame(?:expansion)?/(\\d+)(?:/([\\w-]+))?\\S*$", RegexOption.IGNORE_CASE)

        fun from(typed: String): BggPage? = address.find(typed.trim())?.destructured?.let { (number, name) ->
            number.toIntOrNull()?.takeIf { it > 0 }?.let { BggPage(it, readable(name)) }
        }
    }
}

/** "dragon-eclipse" is shown as "Dragon eclipse". */
fun readable(partOfAddress: String): String = partOfAddress.replace('-', ' ').trim().replaceFirstChar(Char::uppercase)
