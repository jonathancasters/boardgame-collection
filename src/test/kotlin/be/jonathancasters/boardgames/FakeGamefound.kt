package be.jonathancasters.boardgames

import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress

/** Answers like the public API of Gamefound, for the campaigns that a test puts in. */
object FakeGamefound {
    val campaigns = mutableMapOf<String, String>()
    var isAway = false
    val asked = mutableListOf<String>()

    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
        createContext("/api/public/projects/getCrowdfundingProject") { request ->
            val name = request.requestURI.query.removePrefix("urlName=").also(asked::add)
            val answer = campaigns[name].takeUnless { isAway } ?: """{"success":false,"message":"The URL name is missing or invalid."}"""
            request.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
            request.sendResponseHeaders(if (isAway) 503 else if (name in campaigns) 200 else 400, 0)
            request.responseBody.use { it.write(answer.toByteArray()) }
        }
        start()
    }

    val address = "http://localhost:${server.address.port}"

    fun reset() {
        campaigns.clear()
        asked.clear()
        isAway = false
    }

    /** The fields are those of a real answer. */
    fun campaign(urlName: String, name: String, ends: String, picture: String = "https://imgcdn.gamefound.com/projectimage/projects/4607/box.png") {
        campaigns[urlName] = """
            {"projectName":"$name","projectUrlName":"$urlName","projectHomeUrl":"https://gamefound.com/projects/maker/$urlName",
             "projectImageUrl":"$picture","shortDescription":"A card game.","creatorName":"Earthborne Games","creatorUrlName":"maker",
             "campaignStartDate":"2026-12-22T15:00:00Z","campaignEndDate":"$ends","campaignGoal":200000.00,"fundsGathered":376604.34,
             "currencyShortName":"USD","backerCount":2423,"projectType":1}
        """
    }
}
