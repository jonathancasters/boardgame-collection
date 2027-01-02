package be.jonathancasters.boardgames.people

import arrow.core.Either
import arrow.core.raise.either
import be.jonathancasters.boardgames.games.OtherGames
import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.HomeCalendar
import be.jonathancasters.boardgames.access.Invite
import be.jonathancasters.boardgames.access.Invites
import be.jonathancasters.boardgames.notifications.NotifiedDevices
import be.jonathancasters.boardgames.qrcodes.QrCode
import be.jonathancasters.boardgames.ratings.Ratings
import be.jonathancasters.boardgames.web.askForCorrection
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import jakarta.servlet.http.HttpServletResponse
import java.time.ZonedDateTime
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam

@Controller
@RequestMapping("/people")
class PeopleController(
    private val people: People,
    private val invites: Invites,
    private val ratings: Ratings,
    private val settings: AppSettings,
    private val otherGames: OtherGames,
    private val devices: NotifiedDevices,
) {
    data class PersonView(val id: Long, val name: String, val initials: Initials?, val isOwner: Boolean, val link: String?, val lastUsedAt: ZonedDateTime?)

    enum class Done { ADDED, INVITED, RENAMED, REPLACED, REMOVED, RATINGS_REMOVED, FORGOTTEN }

    @GetMapping
    fun list(@RequestParam done: Done?, model: Model): String {
        model.addAttribute("done", done)
        return showList(model)
    }

    @PostMapping
    fun add(
        @RequestParam name: String,
        @RequestParam(defaultValue = "false") invite: Boolean,
        model: Model,
        response: HttpServletResponse,
    ): Any = either {
        val person = people.add(PersonName.of(name).bind()).bind()
        if (invite) {
            invites.replaceFor(person)
            goTo("/people/${person.id}?done=${Done.INVITED}")
        } else {
            goTo("/people?done=${Done.ADDED}")
        }
    }.orAskAgain(name, model, response) {
        model.addAttribute("wantsInvite", invite)
        showList(model)
    }

    @GetMapping("/{id}")
    fun details(@PathVariable id: Long, @RequestParam done: Done?, model: Model): String {
        model.addAttribute("done", done)
        return showPerson(existing(id), model)
    }

    @PostMapping("/{id}/name")
    fun rename(@PathVariable id: Long, @RequestParam name: String, model: Model, response: HttpServletResponse): Any {
        val person = existing(id)
        return either {
            people.rename(person, PersonName.of(name).bind()).bind()
            goTo("/people/$id?done=${Done.RENAMED}")
        }.orAskAgain(name, model, response) { showPerson(person, model) }
    }

    @PostMapping("/{id}/invite")
    fun replaceInvite(@PathVariable id: Long): Any {
        val done = if (invites.of(id) == null) Done.INVITED else Done.REPLACED
        invites.replaceFor(friend(id))
        return goTo("/people/$id?done=$done")
    }

    @PostMapping("/{id}/invite/remove")
    fun removeAccess(@PathVariable id: Long): Any {
        invites.removeAccess(friend(id))
        return goTo("/people/$id?done=${Done.REMOVED}")
    }

    /** Only after their access ended. Until then, a friend's ratings are their own. */
    @PostMapping("/{id}/ratings/remove")
    fun removeRatings(@PathVariable id: Long): Any {
        val friend = friend(id)
        if (invites.of(id) != null) notFound()
        ratings.removeAllOf(friend)
        return goTo("/people/$id?done=${Done.RATINGS_REMOVED}")
    }

    @PostMapping("/{id}/forget")
    fun forget(@PathVariable id: Long, model: Model, response: HttpServletResponse): Any {
        val friend = friend(id)
        if (people.forget(friend)) {
            otherGames.forgetUnplayed()
            return goTo("/people?done=${Done.FORGOTTEN}")
        }
        response.askForCorrection()
        model.addAttribute("hasGames", true)
        return showPerson(friend, model)
    }

    private fun Either<NameProblem, Any>.orAskAgain(typed: String, model: Model, response: HttpServletResponse, page: () -> String): Any =
        fold(
            { problem ->
                response.askForCorrection()
                model.addAttribute("problem", problem)
                model.addAttribute("typedName", typed)
                page()
            },
            { it },
        )

    private fun showList(model: Model): String {
        val links = invites.all()
        model.addAttribute("people", people.all().map { view(it, links[it.id]) })
        return "people"
    }

    private fun showPerson(person: Person, model: Model): String {
        val view = view(person, invites.of(person.id))
        model.addAttribute("person", view)
        model.addAttribute("code", view.link?.let(QrCode::of))
        model.addAttribute("triesNotifications", devices.triesIt(person))
        model.addAttribute("ratings", (person as? Friend)?.let(ratings::countOf) ?: 0)
        return "person"
    }

    private fun view(person: Person, invite: Invite?) = PersonView(
        id = person.id,
        name = person.name,
        initials = person.initials,
        isOwner = person.isOwner,
        link = invite?.let { settings.linkTo("/i/${it.token}") },
        lastUsedAt = invite?.lastUsedAt?.let(HomeCalendar::atHome),
    )

    private fun existing(id: Long): Person = people.find(id) ?: notFound()

    private fun friend(id: Long): Friend = existing(id) as? Friend ?: notFound()
}
