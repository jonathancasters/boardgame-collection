package be.jonathancasters.boardgames.people

import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.access.Invite
import be.jonathancasters.boardgames.access.Invites
import be.jonathancasters.boardgames.web.goTo
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.server.ResponseStatusException
import java.time.ZoneId
import java.time.ZonedDateTime

/** Only for the owner, see SecurityConfig. */
@Controller
@RequestMapping("/people")
class PeopleController(
    private val people: People,
    private val invites: Invites,
    private val settings: AppSettings,
    private val transaction: TransactionTemplate,
) {
    data class PersonView(val person: Person, val link: String?, val lastUsedAt: ZonedDateTime?) {
        val id get() = person.id
        val name get() = person.name
        val isOwner get() = person.isOwner
    }

    @GetMapping
    fun list(@RequestParam done: String?, model: Model): String {
        model.addAttribute("done", done.takeIf { it in listActions })
        return showList(model)
    }

    @PostMapping
    fun add(
        @RequestParam name: String,
        @RequestParam(defaultValue = "false") invite: Boolean,
        model: Model,
        response: HttpServletResponse,
    ): Any = savingName(name, response, model, { showList(model) }) { cleanName ->
        val person = transaction.execute {
            people.add(cleanName).also { if (invite) invites.renewFor(it) }
        }
        if (invite) goTo("/people/${person.id}?done=invited") else goTo("/people?done=added")
    }

    @GetMapping("/{id}")
    fun details(@PathVariable id: Long, @RequestParam done: String?, model: Model): String {
        model.addAttribute("done", done.takeIf { it in personActions })
        return showPerson(id, model)
    }

    @PostMapping("/{id}/name")
    fun rename(@PathVariable id: Long, @RequestParam name: String, model: Model, response: HttpServletResponse): Any {
        val person = existing(id)
        return savingName(name, response, model, { showPerson(id, model) }) { cleanName ->
            people.rename(person.id, cleanName)
            goTo("/people/$id?done=renamed")
        }
    }

    @PostMapping("/{id}/invite")
    fun renewInvite(@PathVariable id: Long): Any {
        val hadLink = invites.of(id) != null
        invites.renewFor(friend(id))
        return goTo("/people/$id?done=${if (hadLink) "replaced" else "invited"}")
    }

    @PostMapping("/{id}/invite/remove")
    fun removeAccess(@PathVariable id: Long): Any {
        invites.remove(friend(id))
        return goTo("/people/$id?done=removed")
    }

    private fun savingName(
        name: String,
        response: HttpServletResponse,
        model: Model,
        again: () -> String,
        save: (String) -> Any,
    ): Any {
        val cleanName = name.trim()
        val problem = when {
            cleanName.isEmpty() -> "people.name-missing"
            cleanName.length > MAX_NAME_LENGTH -> "people.name-long"
            else -> try {
                return save(cleanName)
            } catch (_: NameTakenException) {
                "people.name-taken"
            }
        }
        response.status = HttpStatus.UNPROCESSABLE_CONTENT.value()
        model.addAttribute("problem", problem)
        model.addAttribute("enteredName", name)
        return again()
    }

    private fun showList(model: Model): String {
        val links = invites.all()
        model.addAttribute("people", people.all().map { view(it, links[it.id]) })
        return "people"
    }

    private fun showPerson(id: Long, model: Model): String {
        model.addAttribute("person", view(existing(id), invites.of(id)))
        return "person"
    }

    private fun view(person: Person, invite: Invite?) = PersonView(
        person = person,
        link = invite?.let { "${settings.publicUrl.trimEnd('/')}/i/${it.token}" },
        lastUsedAt = invite?.lastUsedAt?.atZone(ZoneId.of("Europe/Brussels")),
    )

    private fun existing(id: Long): Person = people.find(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

    private fun friend(id: Long): Person =
        existing(id).also { if (it.isOwner) throw ResponseStatusException(HttpStatus.BAD_REQUEST) }

    private companion object {
        val listActions = setOf("added")
        val personActions = setOf("invited", "renamed", "replaced", "removed")
    }
}
