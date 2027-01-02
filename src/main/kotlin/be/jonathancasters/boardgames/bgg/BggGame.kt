package be.jonathancasters.boardgames.bgg

import be.jonathancasters.boardgames.cleanLine
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import java.math.BigDecimal
import java.math.RoundingMode
import javax.xml.parsers.DocumentBuilderFactory

/** What BoardGameGeek says about a game. Null means that it does not know. */
data class BggGame(
    val id: Int,
    val name: String,
    val isExpansion: Boolean,
    val year: Int?,
    val players: IntRange?,
    /** In minutes. */
    val playtime: IntRange?,
    val complexity: BigDecimal?,
    val terms: List<BggTerm>,
    val cover: String?,
    /** How many people rated it, which tells how well-known it is. */
    val raters: Int,
    /** The average of those people, out of 10. */
    val score: BigDecimal?,
    val poll: PlayersPoll = PlayersPoll(),
) {
    val kinds get() = Kinds(namesOf(TermKind.CATEGORY), namesOf(TermKind.MECHANISM))

    private fun namesOf(kind: TermKind) = terms.filter { it.kind == kind }.map { it.name }.toSet()
}

/** One line of a search. The name is the one that fits what was typed, which can be a translation. */
data class BggName(val id: Int, val name: String)

fun namesIn(answer: ByteArray): List<BggName> =
    itemsIn(answer).mapNotNull { item -> item.valueOf("name")?.let { BggName(item.id, it) } }

fun gamesIn(answer: ByteArray): List<BggGame> = itemsIn(answer).mapNotNull { item ->
    val name = item.all("name").find { it.getAttribute("type") == "primary" }?.getAttribute("value")?.cleanLine()
    if (name.isNullOrEmpty()) null else BggGame(
        id = item.id,
        name = name,
        isExpansion = item.getAttribute("type") == "boardgameexpansion",
        year = item.numberOf("yearpublished"),
        players = rangeOf(item.numberOf("minplayers"), item.numberOf("maxplayers"), 1..99),
        playtime = rangeOf(item.numberOf("minplaytime"), item.numberOf("maxplaytime"), 1..6000),
        complexity = item.valueOf("averageweight")?.toBigDecimalOrNull()?.setScale(2, RoundingMode.HALF_UP)?.takeIf { it >= BigDecimal(1) && it <= BigDecimal(5) },
        terms = item.all("link").mapNotNull(::termIn),
        cover = item.all("image").firstOrNull()?.textContent?.trim(),
        raters = item.numberOf("usersrated") ?: 0,
        score = item.valueOf("average")?.toBigDecimalOrNull()?.setScale(2, RoundingMode.HALF_UP)?.takeIf { it >= BigDecimal(1) && it <= BigDecimal(10) },
        poll = PlayersPoll.of(votesIn(item)),
    )
}

private fun termIn(link: Element): BggTerm? {
    val kind = TermKind.entries.find { it.onBgg == link.getAttribute("type") }
    val (id, name) = link.getAttribute("id").toIntOrNull() to link.getAttribute("value").cleanLine()
    return if (kind == null || id == null || name.isEmpty()) null else BggTerm(kind, id, name)
}

/** "4+" says something about more players than the box allows, so it is left out. */
private fun votesIn(item: Element): Map<Int, PlayersPoll.Votes> = item.all("results").mapNotNull { results ->
    val votes = results.all("result").associate { it.getAttribute("value") to (it.getAttribute("numvotes").toIntOrNull() ?: 0) }
    fun of(answer: String) = votes[answer] ?: 0
    results.getAttribute("numplayers").toIntOrNull()?.let { it to PlayersPoll.Votes(of("Best"), of("Recommended"), of("Not Recommended")) }
}.toMap()

/** BoardGameGeek writes 0 for what it does not know, and sometimes knows only one of the two. */
private fun rangeOf(least: Int?, most: Int?, possible: IntRange): IntRange? {
    val from = (least ?: most)?.takeIf { it in possible } ?: return null
    return from..(most?.takeIf { it in possible && it >= from } ?: from)
}

/** Some names hold control characters. One of those makes a whole answer unreadable. */
private val impossibleCharacter = Regex("&#(?:[0-8]|1[124-9]|2\\d|3[01]|x0*(?:[0-8bcef]|1[0-9a-f]));|[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", RegexOption.IGNORE_CASE)

private fun itemsIn(answer: ByteArray): List<Element> = DocumentBuilderFactory.newInstance().apply {
    // Without this, a document can make the server open other files and addresses
    setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
}.newDocumentBuilder().apply { setErrorHandler(null) }.parse(InputSource(StringReader(answer.decodeToString().replace(impossibleCharacter, "")))).documentElement.all("item").filter { it.getAttribute("id").toIntOrNull() != null }

private val Element.id get() = getAttribute("id").toInt()

private fun Element.all(tag: String): List<Element> = getElementsByTagName(tag).let { found -> List(found.length) { found.item(it) as Element } }

private fun Element.valueOf(tag: String): String? = all(tag).firstOrNull()?.getAttribute("value")?.cleanLine()?.ifEmpty { null }

private fun Element.numberOf(tag: String): Int? = valueOf(tag)?.toIntOrNull()?.takeIf { it != 0 }
