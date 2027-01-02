package be.jonathancasters.boardgames.games

import be.jonathancasters.boardgames.bgg.GameCovers
import be.jonathancasters.boardgames.nights.GameNights
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.web.notFound
import java.time.Duration
import org.springframework.http.CacheControl
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable

@Controller
class CoversController(private val games: Games, private val otherGames: OtherGames, private val nights: GameNights, private val covers: GameCovers) {

    @GetMapping("/games/{id:\\d+}/cover")
    fun cover(@PathVariable id: Long, @ModelAttribute("me") me: Person): ResponseEntity<ByteArray> {
        val own = games.find(id)
        val bggId = if (own == null) otherGames.find(id)?.takeIf { isBroughtTo(me, it) }?.bggId else own.details.bggId.takeIf { own.isVisibleTo(me) }
        val picture = bggId?.let(covers::find) ?: notFound()
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG)
            .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePrivate()).body(picture)
    }

    private fun isBroughtTo(me: Person, game: OtherGame) = nights.all().any { it.isFor(me) && game.id in it.brought }
}
