package be.jonathancasters.boardgames.web

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.access.DEVICE_COOKIE
import be.jonathancasters.boardgames.access.Sessions
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse.BodyHandlers
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

/** Error pages are only made by the real web server. */
@SpringBootTest(
    webEnvironment = RANDOM_PORT,
    properties = ["app.owner.username=x", "app.owner.password=x", "app.owner.name=Jonathan", "app.public-url=http://localhost", "app.behind-tunnel=false"],
)
class ErrorPagesTest : AppTest() {
    @LocalServerPort
    var port = 0

    @Autowired
    lateinit var sessions: Sessions

    @Test
    fun `explains what went wrong`() {
        val anna = sessions.start(friend()).token
        fun page(path: String) = HttpClient.newHttpClient().send(
            HttpRequest.newBuilder(URI("http://localhost:$port$path")).header("Cookie", "$DEVICE_COOKIE=$anna").header("Accept", "text/html").build(),
            BodyHandlers.ofString(),
        )
        mapOf("/people" to (403 to "only for the owner"), "/games/0" to (404 to "Nothing here"), "/?weight=x" to (400 to "didn’t understand"))
            .forEach { (path, expected) ->
                assertEquals(expected.first, page(path).statusCode(), path)
                assertContains(page(path).body(), expected.second)
            }
    }
}
