package be.jonathancasters.boardgames.games

import arrow.core.Either
import arrow.core.flatMap
import arrow.core.raise.either
import be.jonathancasters.boardgames.web.goTo
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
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
        model.addAttribute("lists", LabelKind.entries.associateWith(labels::all))
        return "labels"
    }

    @PostMapping("/{kind}")
    fun add(
        @PathVariable kind: LabelKind,
        @RequestParam english: String,
        @RequestParam dutch: String,
        model: Model,
        response: HttpServletResponse,
    ): Any = labelNames(english, dutch).flatMap { labels.add(kind, it) }.orExplain(kind, null, model, response)

    @PostMapping("/{kind}/{id}")
    fun rename(
        @PathVariable kind: LabelKind,
        @PathVariable id: Long,
        @RequestParam english: String,
        @RequestParam dutch: String,
        @RequestParam(defaultValue = "") englishExplanation: String,
        @RequestParam(defaultValue = "") dutchExplanation: String,
        model: Model,
        response: HttpServletResponse,
    ): Any = either {
        model.addAttribute("typed", Label(id, Translated(english, dutch), Translated(englishExplanation, dutchExplanation).takeIf { kind == LabelKind.MECHANICS }))
        val names = labelNames(english, dutch).bind()
        val explanation = explanation(englishExplanation, dutchExplanation).bind()
        labels.rename(kind, id, names).bind()
        if (kind == LabelKind.MECHANICS) labels.explain(id, explanation)
    }.orExplain(kind, id, model, response)

    @PostMapping("/{kind}/{id}/delete")
    fun delete(@PathVariable kind: LabelKind, @PathVariable id: Long, model: Model, response: HttpServletResponse): Any =
        labels.delete(kind, id).orExplain(kind, id, model, response)

    private fun Either<LabelProblem, Unit>.orExplain(kind: LabelKind, id: Long?, model: Model, response: HttpServletResponse): Any =
        fold(
            { problem ->
                response.status = HttpStatus.UNPROCESSABLE_CONTENT.value()
                model.addAttribute("problem", textOf(problem))
                model.addAttribute("gamesInUse", (problem as? LabelProblem.InUse)?.games)
                model.addAttribute("problemKind", kind)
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
