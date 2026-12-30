package be.jonathancasters.boardgames.plays

import arrow.core.getOrElse
import arrow.core.raise.either
import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.CacheControl
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.multipart.MultipartFile
import java.time.Duration

@Controller
class PlaysController(private val plays: Plays, private val games: Games, private val calendar: PlayCalendar) {

    @GetMapping("/games/{id}/plays/new")
    fun newPlay(@PathVariable id: Long, model: Model): String =
        showForm(PlayForm(PlayDetails(calendar.today())), baseGame(id), null, null, model)

    @PostMapping("/games/{id}/plays")
    fun add(@PathVariable id: Long, form: PlayForm, @RequestParam photo: MultipartFile?, model: Model, response: HttpServletResponse): Any {
        val game = baseGame(id)
        return save(form, photo, game, null, model, response) { details -> plays.add(id, details) }
    }

    @GetMapping("/plays/{id}")
    fun play(@PathVariable id: Long, model: Model): String {
        val play = plays.find(id) ?: notFound()
        return showForm(PlayForm(play.details), baseGame(play.gameId), play, null, model)
    }

    @PostMapping("/plays/{id}")
    fun change(
        @PathVariable id: Long,
        form: PlayForm,
        @RequestParam photo: MultipartFile?,
        @RequestParam(defaultValue = "false") removePhoto: Boolean,
        model: Model,
        response: HttpServletResponse,
    ): Any {
        val play = plays.find(id) ?: notFound()
        return save(form, photo, baseGame(play.gameId), play, model, response) { details ->
            plays.change(play, details)
            if (removePhoto) plays.removePhoto(id)
            id
        }
    }

    @GetMapping("/plays/{id:\\d+}/photo")
    fun photo(@PathVariable id: Long, @ModelAttribute("me") me: Person): ResponseEntity<ByteArray> {
        val play = plays.find(id)?.takeIf { games.find(it.gameId)?.isVisibleTo(me) == true } ?: notFound()
        val photo = plays.photoOf(play.id) ?: notFound()
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG)
            .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePrivate()).body(photo.jpeg)
    }

    @PostMapping("/plays/{id}/delete")
    fun delete(@PathVariable id: Long): Any {
        val play = plays.find(id) ?: notFound()
        plays.delete(id)
        return goTo("/games/${play.gameId}#plays")
    }

    private fun save(
        form: PlayForm,
        file: MultipartFile?,
        game: Game,
        play: Play?,
        model: Model,
        response: HttpServletResponse,
        save: (PlayDetails) -> Long,
    ): Any = either {
        val details = form.toDetails(calendar).bind()
        val photo = file?.takeUnless { it.isEmpty }?.let { Photo.of(it.bytes).bind() }
        val id = save(details)
        if (photo != null) plays.addPhoto(id, photo)
        goTo("${game.address}${if (play == null) "?logged=$id" else ""}#plays")
    }.getOrElse { problem ->
        response.status = HttpStatus.UNPROCESSABLE_CONTENT.value()
        showForm(form, game, play, problem, model)
    }

    private fun showForm(form: PlayForm, game: Game, play: Play?, problem: PlayProblem?, model: Model): String {
        model.addAttribute("form", form)
        model.addAttribute("game", game)
        model.addAttribute("play", play)
        model.addAttribute("problem", problem)
        model.addAttribute("expansions", games.expansionsOf(game.id).filter { it.isInCollection || it.id in form.expansions })
        model.addAttribute("people", plays.peopleByLastPlay())
        model.addAttribute("start", calendar.start)
        model.addAttribute("today", calendar.today())
        return "play-form"
    }

    private fun baseGame(id: Long): Game = games.find(id)?.takeUnless { it.isExpansion } ?: notFound()
}
