package be.jonathancasters.boardgames.notifications

import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.access.deviceToken
import be.jonathancasters.boardgames.language.Language
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.web.askForCorrection
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.core.io.ClassPathResource
import org.springframework.http.CacheControl
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import java.util.Locale

@Controller
class NotificationsController(
    private val devices: NotifiedDevices,
    private val services: PushServices,
    private val sender: PushSender,
    private val notifier: Notifier,
    private val people: People,
    private val settings: AppSettings,
) {
    /** Shows notifications while the app is closed. Its address cannot change, so nobody may keep an old one. */
    @GetMapping("/worker.js", produces = ["text/javascript"])
    fun worker(): ResponseEntity<ClassPathResource> = ResponseEntity.ok().cacheControl(CacheControl.noCache()).body(ClassPathResource("worker.js"))

    @GetMapping("/notifications")
    fun show(@ModelAttribute("me") me: Person, request: HttpServletRequest, model: Model): String {
        model.addAttribute("device", devices.find(tokenOf(me, request)))
        model.addAttribute("key", asText(sender.keys.publicPoint()))
        return "notifications"
    }

    @PostMapping("/notifications")
    fun turnOn(
        @RequestParam address: String,
        @RequestParam key: String,
        @RequestParam secret: String,
        @ModelAttribute("me") me: Person,
        request: HttpServletRequest,
        response: HttpServletResponse,
        model: Model,
        locale: Locale,
    ): Any {
        val token = tokenOf(me, request)
        val device = address.takeIf(services::accepts)?.let { PushAddress.of(it, key, secret) }
        if (device == null) {
            response.askForCorrection()
            model.addAttribute("isRefused", true)
            return show(me, request, model)
        }
        devices.turnOn(token, device, Language.of(locale.language) ?: Language.DUTCH)
        return goTo("/notifications")
    }

    @PostMapping("/notifications/topics")
    fun choose(@RequestParam(defaultValue = "") topics: Set<Topic>, @ModelAttribute("me") me: Person, request: HttpServletRequest): Any {
        val token = tokenOf(me, request)
        if (topics.isEmpty()) devices.turnOff(token) else devices.choose(token, topics)
        return goTo("/notifications?saved")
    }

    @PostMapping("/notifications/test")
    fun test(@ModelAttribute("me") me: Person, request: HttpServletRequest): Any {
        devices.find(tokenOf(me, request))?.let { notifier.test(it, settings.push.testDelay) }
        return goTo("/notifications?tested")
    }

    @PostMapping("/notifications/off")
    fun turnOff(@ModelAttribute("me") me: Person, request: HttpServletRequest): Any {
        devices.turnOff(tokenOf(me, request))
        return goTo("/notifications")
    }

    @PostMapping("/people/{id}/notifications")
    fun letTry(@PathVariable id: Long, @RequestParam allowed: Boolean): Any {
        devices.letTry(people.find(id) as? Friend ?: notFound(), allowed)
        return goTo("/people/$id")
    }

    private fun tokenOf(me: Person, request: HttpServletRequest): String = request.deviceToken(settings)?.takeIf { devices.isFor(me) } ?: notFound()
}
