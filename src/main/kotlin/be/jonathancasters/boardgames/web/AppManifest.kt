package be.jonathancasters.boardgames.web

import org.springframework.context.MessageSource
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.GetMapping
import java.util.Locale

@Controller
class AppManifest(private val texts: MessageSource) {

    /** Describes the app for the home screen of a phone. */
    @GetMapping("/app.webmanifest", produces = ["application/manifest+json"])
    fun manifest(locale: Locale): ResponseEntity<Map<String, Any>> {
        val name = texts.getMessage("app.name", null, locale)
        fun icon(size: Int) = mapOf(
            "src" to "/icons/icon-$size.png", "sizes" to "${size}x$size", "type" to "image/png", "purpose" to "any maskable",
        )
        return ResponseEntity.ok(
            mapOf(
                "id" to "/", "start_url" to "/", "scope" to "/", "display" to "standalone",
                "name" to name, "short_name" to name, "lang" to locale.language,
                "background_color" to "#f4e6d0", "theme_color" to "#a3432a",
                "icons" to listOf(icon(192), icon(512)),
            ),
        )
    }
}
