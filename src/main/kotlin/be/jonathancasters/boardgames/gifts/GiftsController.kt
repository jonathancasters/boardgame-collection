package be.jonathancasters.boardgames.gifts

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.games.LabelKind
import be.jonathancasters.boardgames.games.Labels
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.ratings.Ratings
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import be.jonathancasters.boardgames.wishes.Shop
import be.jonathancasters.boardgames.wishes.Wishes
import be.jonathancasters.boardgames.wishes.bggLink
import be.jonathancasters.boardgames.wishes.priceComparison
import be.jonathancasters.boardgames.wishes.shopsOf
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import java.util.Locale

/** Friends look for a gift for the owner. He does not see any of this. */
@Controller
@RequestMapping("/gifts")
class GiftsController(
    private val gifts: Gifts,
    private val wishes: Wishes,
    private val games: Games,
    private val ratings: Ratings,
    private val labels: Labels,
    private val people: People,
) {
    /** Never holds the note of the owner. */
    data class IdeaView(val id: Long, val name: String, val price: Int?, val isFavourite: Boolean, val players: IntRange?, val base: String?, val because: Game?, val bgg: String, val comparison: String, val shops: List<Shop>)

    data class GiftView(val id: Long, val name: String, val isStillWanted: Boolean)

    @GetMapping
    fun find(@RequestParam budget: String?, @ModelAttribute("me") me: Person, model: Model): Any {
        val friend = me as? Friend ?: return goTo("/wishes")
        val most = budget?.trim()?.toIntOrNull()?.takeIf { it > 0 }
        val all = wishes.all()
        model.addAttribute("ownerName", people.owner().firstName)
        model.addAttribute("budget", most)
        model.addAttribute("isAsked", budget != null)
        model.addAttribute("mine", gifts.of(friend).map { gift -> GiftView(gift.id, gift.name, all.any { it.id == gift.wishId && it.canBeGiven }) })
        if (budget != null) {
            val ideas = GiftIdeas(all, gifts.taken(), games.all(), ratings.perGame(), friend, ::mechanicIds, most)
            model.addAttribute("ideas", ideas.found.map(::view))
            model.addAttribute("withoutPrice", ideas.withoutPrice)
        }
        return "gifts"
    }

    @PostMapping("/wishes/{id}")
    fun choose(@PathVariable id: Long, @ModelAttribute("me") me: Person): Any {
        val friend = me as? Friend ?: notFound()
        val wish = wishes.find(id)?.takeIf { it.canBeGiven }
        return goTo(if (wish != null && gifts.choose(friend, wish)) "/gifts?chosen" else "/gifts?gone")
    }

    @PostMapping("/{id}/leave")
    fun leave(@PathVariable id: Long, @ModelAttribute("me") me: Person): Any {
        gifts.leave(me as? Friend ?: notFound(), id)
        return goTo("/gifts")
    }

    private fun mechanicIds(onBgg: List<String>): Set<Long> {
        val ours = ourMechanics(onBgg)
        return labels.all(LabelKind.MECHANICS).filter { it.name(Locale.ENGLISH) in ours }.map { it.id }.toSet()
    }

    private fun view(idea: GiftIdea) = with(idea.wish.details) {
        IdeaView(idea.wish.id, name, price, idea.wish.isFavourite, idea.wish.facts.players, idea.base?.name, idea.becauseOf, bggLink(this), priceComparison(name), shopsOf(this))
    }
}
