package be.jonathancasters.boardgames.web

import org.springframework.context.MessageSource
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.servlet.resource.ResourceUrlProvider
import java.util.Locale

@Controller
class AppManifest(private val texts: MessageSource, private val files: ResourceUrlProvider) {

    /** Describes the app for the home screen of a phone. */
    @GetMapping("/app.webmanifest", produces = ["application/manifest+json"])
    fun manifest(locale: Locale): ResponseEntity<Map<String, Any>> {
        val name = texts.getMessage("app.name", null, locale)
        fun icon(file: String, size: Int, purpose: String) = mapOf(
            // An address that changes with the picture, because phones keep a file for a year
            "src" to files.getForLookupPath("/icons/$file-$size.png"), "sizes" to "${size}x$size", "type" to "image/png", "purpose" to purpose,
        )
        return ResponseEntity.ok(
            mapOf(
                "id" to "/", "start_url" to "/", "scope" to "/", "display" to "standalone",
                "name" to name, "short_name" to name, "lang" to locale.language,
                "background_color" to "#f4e6d0", "theme_color" to "#a3432a",
                // Android cuts a maskable icon into a shape of its own, so that one has more room around the drawing
                "icons" to listOf(192, 512).flatMap { listOf(icon("icon", it, "any"), icon("icon-round", it, "maskable")) },
            ),
        )
    }
}
