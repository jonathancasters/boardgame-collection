package be.jonathancasters.boardgames.bgg

import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.web.notFound
import org.springframework.http.CacheControl
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import java.time.Duration

@Controller
class CoversController(private val games: Games, private val covers: GameCovers) {

    @GetMapping("/games/{id:\\d+}/cover")
    fun cover(@PathVariable id: Long, @ModelAttribute("me") me: Person): ResponseEntity<ByteArray> {
        val game = games.find(id)?.takeIf { it.isVisibleTo(me) } ?: notFound()
        val picture = game.details.bggId?.let(covers::find) ?: notFound()
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG)
            .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePrivate()).body(picture)
    }
}
