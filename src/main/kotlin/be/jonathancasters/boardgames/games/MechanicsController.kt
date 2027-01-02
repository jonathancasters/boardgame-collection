package be.jonathancasters.boardgames.games

import arrow.core.flatMap
import java.text.Collator
import java.util.Locale
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping

@Controller
class MechanicsController(private val labels: Labels, private val games: Games) {
    /** Every mechanic that is explained or used, with how many games on the shelf have it. */
    @GetMapping("/mechanics")
    fun mechanics(model: Model, locale: Locale): String {
        data class MechanicView(val id: Long, val name: String, val explanation: String?, val games: Int)
        val games = games.all().filter { it.isOnShelf }.flatMap { it.details.allMechanicIds }.groupingBy { it }.eachCount()
        val mechanics = labels.all(LabelKind.MECHANICS).map { MechanicView(it.id, it.name(locale), it.explanation?.of(locale), games[it.id] ?: 0) }
        model.addAttribute("mechanics", mechanics.filter { it.games > 0 || it.explanation != null }.sortedWith(compareBy(Collator.getInstance(locale)) { it.name }))
        return "mechanics"
    }
}
