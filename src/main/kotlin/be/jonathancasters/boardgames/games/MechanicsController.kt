package be.jonathancasters.boardgames.games

import java.text.Collator
import java.util.Locale
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping

/** What kinds of games there are, and what the "good for" labels mean. */
@Controller
class MechanicsController(private val labels: Labels, private val games: Games) {
    data class Explained(val id: Long, val name: String, val explanation: String?, val games: Int)

    @GetMapping("/mechanics")
    fun mechanics(model: Model, locale: Locale): String {
        val onShelf = games.all().filter { it.isOnShelf }
        model.addAttribute("categories", mostUsed(onShelf.flatMap { it.kinds.categories }))
        model.addAttribute("mechanisms", mostUsed(onShelf.flatMap { it.kinds.mechanisms }))
        model.addAttribute("tags", labels.all().map { label -> Explained(label.id, label.name(locale), label.explanation.of(locale), onShelf.count { label.id in it.details.tagIds }) }
            .filter { it.games > 0 || it.explanation != null }.sortedWith(compareBy(Collator.getInstance(locale)) { it.name }))
        return "mechanics"
    }

    /** Each with its number of games on the shelf. */
    private fun mostUsed(names: List<String>): Map<String, Int> =
        names.groupingBy { it }.eachCount().entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).associate { it.key to it.value }
}
