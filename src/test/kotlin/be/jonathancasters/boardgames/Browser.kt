package be.jonathancasters.boardgames

import jakarta.servlet.http.Cookie
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders
import java.net.URI

/** Keeps cookies between requests, like a real browser on one device. */
class Browser(private val mvc: MockMvc) {
    private val cookies = mutableMapOf<String, Cookie>()

    /** The language the phone asks for. */
    var language = "en"

    /** The address Cloudflare reports for this visitor. */
    var address = "203.0.113.7"

    fun get(path: String): MockHttpServletResponse = send(MockMvcRequestBuilders.get(URI.create(path)))

    fun post(path: String, vararg fields: Pair<String, String>): MockHttpServletResponse =
        send(MockMvcRequestBuilders.post(path).with(csrf()).apply { fields.forEach { (name, value) -> param(name, value) } })

    fun send(request: AbstractMockHttpServletRequestBuilder<*>): MockHttpServletResponse {
        request.header("Accept-Language", language).header("CF-Connecting-IP", address)
        if (cookies.isNotEmpty()) request.cookie(*cookies.values.toTypedArray())
        val response = mvc.perform(request).andReturn().response
        response.cookies.forEach { if (it.maxAge == 0) cookies.remove(it.name) else cookies[it.name] = it }
        return response
    }
}
