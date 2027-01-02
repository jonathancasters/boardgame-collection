package be.jonathancasters.boardgames.games

import arrow.core.Either
import arrow.core.flatMap
import arrow.core.raise.either
import be.jonathancasters.boardgames.web.askForCorrection
import be.jonathancasters.boardgames.web.goTo
import jakarta.servlet.http.HttpServletResponse
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam

@Controller
@RequestMapping("/labels")
class LabelsController(private val labels: Labels) {

    @GetMapping
    fun page(model: Model): String {
        model.addAttribute("labels", labels.all())
        return "labels"
    }

    @PostMapping
    fun add(
        @RequestParam english: String,
        @RequestParam dutch: String,
        model: Model,
        response: HttpServletResponse,
    ): Any = labelNames(english, dutch).flatMap { labels.add(it) }.orExplain(null, model, response)

    @PostMapping("/{id}")
    fun rename(
        @PathVariable id: Long,
        @RequestParam english: String,
        @RequestParam dutch: String,
        @RequestParam(defaultValue = "") englishExplanation: String,
        @RequestParam(defaultValue = "") dutchExplanation: String,
        model: Model,
        response: HttpServletResponse,
    ): Any = either {
        model.addAttribute("typed", Label(id, Translated(english, dutch), Translated(englishExplanation, dutchExplanation)))
        val names = labelNames(english, dutch).bind()
        val explanation = explanation(englishExplanation, dutchExplanation).bind()
        labels.rename(id, names).bind()
        labels.explain(id, explanation)
    }.orExplain(id, model, response)

    @PostMapping("/{id}/delete")
    fun delete(@PathVariable id: Long, model: Model, response: HttpServletResponse): Any =
        labels.delete(id).orExplain(id, model, response)

    private fun Either<LabelProblem, Unit>.orExplain(id: Long?, model: Model, response: HttpServletResponse): Any =
        fold(
            { problem ->
                response.askForCorrection()
                model.addAttribute("problem", textOf(problem))
                model.addAttribute("gamesInUse", (problem as? LabelProblem.InUse)?.games)
                model.addAttribute("problemId", id)
                page(model)
            },
            { goTo("/labels") },
        )

    private fun textOf(problem: LabelProblem) = when (problem) {
        LabelProblem.Missing -> "labels.missing"
        LabelProblem.TooLong -> "labels.long"
        LabelProblem.Taken -> "labels.taken"
        LabelProblem.ExplanationTooLong -> "labels.explanation.long"
        is LabelProblem.InUse -> "labels.in-use"
    }
}
