package be.jonathancasters.boardgames.plays

import arrow.core.getOrElse
import arrow.core.raise.Raise
import arrow.core.raise.either
import arrow.core.raise.ensure
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.games.OtherGames
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.stopwatch.Stopwatch
import be.jonathancasters.boardgames.web.askForCorrection
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import jakarta.servlet.http.HttpServletResponse
import java.time.Duration
import java.time.LocalDate
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.CacheControl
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

@Controller
class PlaysController(
    private val plays: Plays,
    private val games: Games,
    private val playedGames: PlayedGames,
    private val otherGames: OtherGames,
    private val calendar: PlayCalendar,
    private val stopwatch: Stopwatch,
) {

    /** The quick way: type the name of any game, also one of someone else. */
    @GetMapping("/plays/new")
    fun quickPlay(
        @RequestParam(defaultValue = "") game: String,
        @RequestParam players: Set<Long>?,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
        @ModelAttribute("me") me: Owner,
        model: Model,
    ): String =
        showForm(PlayForm(PlayDetails(date ?: calendar.today(), playerIds = players ?: setOf(me.id))).copy(game = game), null, null, null, model)

    @PostMapping("/plays/new")
    fun addQuickly(form: PlayForm, @RequestParam photo: MultipartFile?, @ModelAttribute("me") me: Owner, model: Model, response: HttpServletResponse): Any =
        save(form, photo, null, null, model, response) { details ->
            playedGames.log(form.game, details, me).bind().also { (game) -> stopwatch.clearAfter(game.id, details) }
        }

    @GetMapping("/games/{id}/plays/new")
    fun newPlay(
        @PathVariable id: Long,
        @RequestParam players: Set<Long>?,
        @RequestParam expansions: Set<Long>?,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
        @RequestParam minutes: Int?,
        @ModelAttribute("me") me: Owner,
        model: Model,
    ): String =
        showForm(PlayForm(PlayDetails(date ?: calendar.today(), 1, expansions.orEmpty(), players ?: setOf(me.id), minutes = minutes)), baseGame(id), null, null, model)

    @PostMapping("/games/{id}/plays")
    fun add(@PathVariable id: Long, form: PlayForm, @RequestParam photo: MultipartFile?, model: Model, response: HttpServletResponse): Any {
        val game = baseGame(id)
        return save(form, photo, game, null, model, response) { details -> game to plays.add(id, details).also { stopwatch.clearAfter(id, details) } }
    }

    @GetMapping("/plays/{id}")
    fun play(@PathVariable id: Long, model: Model): String {
        val play = plays.find(id) ?: notFound()
        return showForm(PlayForm(play.details), playedGames.find(play.gameId), play, null, model)
    }

    @PostMapping("/plays/{id}")
    fun change(
        @PathVariable id: Long,
        form: PlayForm,
        @RequestParam photo: MultipartFile?,
        @RequestParam(defaultValue = "false") removePhoto: Boolean,
        @ModelAttribute("me") me: Owner,
        model: Model,
        response: HttpServletResponse,
    ): Any {
        val play = plays.find(id) ?: notFound()
        val game = playedGames.find(play.gameId) ?: notFound()
        return save(form, photo, game, play, model, response) { details ->
            ensure(play.result == null || details.times == 1) { PlayProblem.TIMES_WITH_RESULT }
            plays.change(play, game.playedBy(me, details))
            if (removePhoto) plays.removePhoto(id)
            game to id
        }
    }

    @GetMapping("/plays/{id:\\d+}/photo")
    fun photo(@PathVariable id: Long, @ModelAttribute("me") me: Person): ResponseEntity<ByteArray> {
        val play = plays.find(id)?.takeIf { me is Owner || games.find(it.gameId)?.isVisibleTo(me) == true } ?: notFound()
        val photo = plays.photoOf(play.id) ?: notFound()
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG)
            .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePrivate()).body(photo.jpeg)
    }

    @PostMapping("/plays/{id}/delete")
    fun delete(@PathVariable id: Long): Any {
        val play = plays.find(id) ?: notFound()
        val game = playedGames.find(play.gameId) ?: notFound()
        playedGames.delete(play)
        return goTo(game.addressOfPlays(play.details))
    }

    private fun save(
        form: PlayForm,
        file: MultipartFile?,
        game: PlayedGame?,
        play: Play?,
        model: Model,
        response: HttpServletResponse,
        save: Raise<PlayProblem>.(PlayDetails) -> Pair<PlayedGame, Long>,
    ): Any = either {
        val details = form.toDetails(calendar).bind()
        val photo = file?.takeUnless { it.isEmpty }?.let { Photo.of(it.bytes).bind() }
        val (played, id) = save(details)
        if (photo != null) plays.addPhoto(id, photo)
        goTo(if (asksWhoWon(before = play, plays.find(id)!!)) "/plays/$id/result?logged=${play == null}" else played.addressOfPlays(details, logged = id.takeIf { play == null }))
    }.getOrElse { problem ->
        response.askForCorrection()
        showForm(form, game, play, problem, model)
    }

    private fun asksWhoWon(before: Play?, saved: Play) =
        saved.details.canHaveResult && if (before == null) saved.details.playerIds.size > 1 else before.result is Competed && before.details.playerIds != saved.details.playerIds

    private fun showForm(form: PlayForm, game: PlayedGame?, play: Play?, problem: PlayProblem?, model: Model): String {
        model.addAttribute("form", form)
        model.addAttribute("game", game)
        model.addAttribute("play", play)
        model.addAttribute("problem", problem)
        model.addAttribute("expansions", game?.let { games.expansionsOf(it.id) }.orEmpty().filter { it.isInCollection || it.id in form.expansions })
        if (game == null) model.addAttribute("knownGames", (games.all().filterNot { it.isExpansion }.map { it.name } + otherGames.all().map { it.name }).sorted())
        model.addAttribute("countingStarts", calendar.start.takeUnless { calendar.hasStarted() })
        model.addAttribute("people", plays.peopleByLastPlay())
        model.addAttribute("start", calendar.start)
        model.addAttribute("today", calendar.today())
        return "play-form"
    }

    private fun baseGame(id: Long): PlayedGame = playedGames.find(id)?.takeUnless { it.isOther } ?: notFound()
}
