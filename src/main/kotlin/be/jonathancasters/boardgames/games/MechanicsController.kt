package be.jonathancasters.boardgames.games

import java.text.Collator
import java.util.Locale
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping

/** What the mechanics and "good for" labels mean. */
@Controller
class MechanicsController(private val labels: Labels, private val games: Games) {
    data class Explained(val id: Long, val name: String, val explanation: String?, val games: Int)

    @GetMapping("/mechanics")
    fun mechanics(model: Model, locale: Locale): String {
        val onShelf = games.all().filter { it.isOnShelf }.map { it.details }
        model.addAttribute("mechanics", explained(LabelKind.MECHANICS, onShelf.flatMap { it.allMechanicIds }, locale))
        model.addAttribute("tags", explained(LabelKind.TAGS, onShelf.flatMap { it.tagIds }, locale))
        return "mechanics"
    }

    /** Every label that is explained or used, with how many games on the shelf have it. */
    private fun explained(kind: LabelKind, used: List<Long>, locale: Locale): List<Explained> =
        labels.all(kind).map { label -> Explained(label.id, label.name(locale), label.explanation.of(locale), used.count { it == label.id }) }
            .filter { it.games > 0 || it.explanation != null }.sortedWith(compareBy(Collator.getInstance(locale)) { it.name })
}
