package be.jonathancasters.boardgames

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.util.concurrent.Executors
import javax.imageio.ImageIO

/** Answers like the XML API of BoardGameGeek, for the games that a test puts in. */
object FakeBgg {
    private class Item(val name: String, val xml: String)

    private val items = mutableMapOf<Int, Item>()
    /** The statuses of the next answers. After those, everything is well. */
    val troubles = ArrayDeque<Int>()
    val asked = mutableListOf<String>()
    val tokens = mutableListOf<String?>()
    val pictures = mutableMapOf<String, ByteArray>()
    /** Sends the start of an answer, and then nothing any more. */
    var stalls = false
    /** Instead of the real answer. */
    var nonsense: String? = null

    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
        createContext("/xmlapi2/search") { request ->
            val (type, query) = request.requestURI.rawQuery.split("&").map { URLDecoder.decode(it.substringAfter("="), Charsets.UTF_8) }
            val found = items.filterValues { query.lowercase() in it.name.lowercase() }
            // The real one also calls an expansion a game here
            request.answer("<items total=\"${found.size}\">" + found.map { (id, item) -> "<item type=\"$type\" id=\"$id\"><name type=\"primary\" value=\"${item.name}\"/></item>" }.joinToString("") + "</items>")
        }
        createContext("/xmlapi2/thing") { request ->
            val ids = request.requestURI.query.substringAfter("id=").split(",").map { it.toInt() }
            request.answer("<items>" + ids.mapNotNull { items[it]?.xml }.joinToString("") + "</items>")
        }
        createContext("/pictures") { request ->
            note(request)
            val picture = pictures[request.requestURI.path]
            request.sendResponseHeaders(troubles.removeFirstOrNull() ?: if (picture == null) 404 else 200, 0)
            request.responseBody.use { it.write(picture ?: byteArrayOf()) }
        }
        executor = Executors.newCachedThreadPool()
        start()
    }

    val address = "http://localhost:${server.address.port}"

    private fun note(request: HttpExchange) {
        asked += request.requestURI.toString()
        tokens += request.requestHeaders.getFirst("Authorization")
    }

    private fun HttpExchange.answer(xml: String) {
        note(this)
        sendResponseHeaders(troubles.removeFirstOrNull() ?: 200, 0)
        if (stalls) { responseBody.write("<items>".toByteArray()); responseBody.flush(); Thread.sleep(3000) }
        responseBody.use { it.write((nonsense ?: "<?xml version=\"1.0\" encoding=\"utf-8\"?>$xml").toByteArray()) }
    }

    fun reset() {
        listOf(items, pictures).forEach { it.clear() }
        listOf(troubles, asked, tokens).forEach { it.clear() }
        nonsense = null
        stalls = false
    }

    /** The fields are those of a real answer, where 0 means unknown. */
    fun game(
        id: Int, name: String, year: Int = 2017, players: Pair<Int, Int> = 2 to 4, playtime: Pair<Int, Int> = 30 to 45, weight: String = "1.7677",
        raters: Int = 100, isExpansion: Boolean = false, mechanics: List<String> = listOf("Open Drafting", "Pattern Building"), categories: List<String> = listOf("Abstract Strategy"), cover: String? = null, score: String = "7.7",
        /** Best, recommended and not recommended. */
        poll: Map<String, List<Int>> = emptyMap(),
    ) {
        items[id] = Item(name, """
            <item type="${if (isExpansion) "boardgameexpansion" else "boardgame"}" id="$id">
            <thumbnail>https://cf.geekdo-images.com/thumb.jpg</thumbnail>${cover?.let { "<image>$it</image>" }.orEmpty()}
            <name type="primary" sortindex="1" value="$name"/><name type="alternate" sortindex="1" value="Another $name"/>
            <description>Tiles &amp;amp; more.</description><yearpublished value="$year"/>
            <minplayers value="${players.first}"/><maxplayers value="${players.second}"/>
            <poll name="suggested_numplayers" title="Players" totalvotes="1">${poll.entries.joinToString("") { (number, votes) -> """<results numplayers="$number">${listOf("Best", "Recommended", "Not Recommended").zip(votes).joinToString("") { (answer, count) -> """<result value="$answer" numvotes="$count"/>""" }}</results>""" }}</poll>
            <playingtime value="${playtime.second}"/><minplaytime value="${playtime.first}"/><maxplaytime value="${playtime.second}"/><minage value="8"/>
            ${categories.joinToString("") { """<link type="boardgamecategory" id="1009" value="$it"/>""" }}${mechanics.joinToString("") { """<link type="boardgamemechanic" id="2041" value="$it"/>""" }}
            <statistics page="1"><ratings><usersrated value="$raters"/><average value="$score"/><ranks><rank type="subtype" id="1" name="boardgame" value="91"/></ranks><averageweight value="$weight"/></ratings></statistics>
            </item>""")
    }

    fun picture(name: String, width: Int = 900, height: Int = 600): String {
        val file = ByteArrayOutputStream().also { ImageIO.write(BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "png", it) }.toByteArray()
        pictures["/pictures/$name"] = file
        return "$address/pictures/$name"
    }
}
