package be.jonathancasters.boardgames.stopwatch

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.util.UriComponentsBuilder

/** Measures how long a game takes. What it found goes to the form for a play, where the owner can still correct it. */
@Controller
@RequestMapping("/stopwatch")
class StopwatchController(private val stopwatch: Stopwatch, private val games: Games) {

    @GetMapping
    fun show(model: Model): Any {
        model.addAttribute("timed", stopwatch.view(games) ?: return goTo("/"))
        return "stopwatch"
    }

    @PostMapping
    fun start(@RequestParam game: Long, @RequestParam players: Set<Long>?, @RequestParam expansions: Set<Long>?): Any {
        val played = games.find(game)?.takeIf { it.isInCollection && !it.isExpansion } ?: notFound()
        stopwatch.start(played.id, players.orEmpty(), expansions.orEmpty())
        return goTo("/stopwatch")
    }

    @PostMapping("/stop")
    fun stop(): Any {
        stopwatch.stop()
        return goTo(stopwatch.now()?.let { playAddress(it) } ?: "/")
    }

    @PostMapping("/continue")
    fun goOn(): Any {
        stopwatch.goOn()
        return goTo("/stopwatch")
    }

    @PostMapping("/clear")
    fun clear(): Any {
        stopwatch.clear()
        return goTo("/")
    }

    private fun playAddress(timing: Timing): String = with(stopwatch.playOf(timing)) {
        UriComponentsBuilder.fromPath("/games/${timing.gameId}/plays/new").queryParam("players", playerIds).queryParam("expansions", expansionIds)
            .queryParam("date", date).apply { minutes?.let { queryParam("minutes", it) } }.toUriString()
    }
}

data class TimedGame(val game: Game, val seconds: Long, val isRunning: Boolean) {
    val minutes = (seconds / 60).coerceAtLeast(1)
}
