package be.jonathancasters.boardgames.web

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.access.deviceCookie
import be.jonathancasters.boardgames.access.Sessions
import be.jonathancasters.boardgames.people.Person
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import java.net.CookieManager
import java.net.HttpCookie
import java.net.Socket
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse
import java.net.http.HttpResponse.BodyHandlers
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

/** What only the real web server shows: error pages, and the token behind every form. */
@SpringBootTest(
    webEnvironment = RANDOM_PORT,
    properties = ["app.owner.username=x", "app.owner.password=x", "app.owner.name=Jonathan", "app.public-url=http://localhost", "app.behind-proxy=false"],
)
class WebServerTest : AppTest() {
    @LocalServerPort
    var port = 0

    @Autowired
    lateinit var sessions: Sessions

    @Autowired
    lateinit var settings: AppSettings

    private inner class Phone(person: Person) {
        private val cookies = CookieManager()
        private val client = HttpClient.newBuilder().cookieHandler(cookies).build()

        init {
            val cookie = HttpCookie(settings.deviceCookie, sessions.start(person).token).apply { path = "/"; version = 0 }
            cookies.cookieStore.add(URI("http://localhost:$port"), cookie)
        }

        fun get(path: String): HttpResponse<String> = send(request(path))

        fun post(path: String, form: String): HttpResponse<String> =
            send(request(path).header("Content-Type", "application/x-www-form-urlencoded").POST(BodyPublishers.ofString(form)))

        private fun request(path: String) = HttpRequest.newBuilder(URI("http://localhost:$port$path")).header("Accept", "text/html").header("Accept-Language", "en")
        private fun send(request: HttpRequest.Builder) = client.send(request.build(), BodyHandlers.ofString())
    }

    @Test
    fun `explains what went wrong`() {
        val phone = Phone(friend())
        mapOf("/people" to (403 to "only for the owner"), "/games/0" to (404 to "Nothing here"), "/?complexity=x" to (400 to "didn’t understand"))
            .forEach { (path, expected) ->
                val page = phone.get(path)
                assertEquals(expected.first, page.statusCode(), path)
                assertContains(page.body(), expected.second)
            }
    }

    @Test
    fun `a form still works after another page was opened`() {
        val azul = game()
        val phone = Phone(friend())
        fun tokenIn(page: String) = Regex("name=\"_csrf\" value=\"([^\"]+)\"").find(page)!!.groupValues[1]
        val token = tokenIn(phone.get("/games/$azul").body())
        phone.get("/")
        assertEquals(303, phone.post("/games/$azul/rating", "score=8&_csrf=$token").statusCode())
        assertEquals(403, phone.post("/games/$azul/rating", "score=8").statusCode())
    }

    /** Only the start of the file is sent, so an answer means that nobody waited for the rest. */
    @Test
    fun `does not even read a file from a stranger`() {
        listOf("/login", "/css/app.css", "/actuator/health").forEach { path ->
            val head = "POST $path HTTP/1.1\r\nHost: localhost\r\nContent-Type: multipart/form-data; boundary=x\r\nContent-Length: 1000000\r\n\r\n--x\r\n"
            val answer = Socket("localhost", port).use { socket ->
                socket.soTimeout = 5000
                socket.getOutputStream().apply { write(head.toByteArray()); flush() }
                socket.getInputStream().bufferedReader().readLine()
            }
            assertContains(answer, "403", message = path)
        }
    }

    @Test
    @Covers("qr-codes / App runs on a laptop")
    fun `refuses to print codes that would stop working`() {
        val laptop = Phone(owner)
        assertContains(laptop.get("/qr-codes").body(), "Printing has to wait")
        assertEquals("/qr-codes", laptop.get("/qr-codes/print?game=${game()}").headers().firstValue("Location").get().substringAfter("$port"))
    }
}
