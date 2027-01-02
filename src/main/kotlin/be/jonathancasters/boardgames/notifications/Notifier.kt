package be.jonathancasters.boardgames.notifications

import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.HomeCalendar
import be.jonathancasters.boardgames.access.Sessions
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.nights.GameNight
import be.jonathancasters.boardgames.nights.GameNights
import be.jonathancasters.boardgames.nights.Guest
import be.jonathancasters.boardgames.nights.GuestAnswered
import be.jonathancasters.boardgames.nights.NightCancelled
import be.jonathancasters.boardgames.nights.NightChanged
import be.jonathancasters.boardgames.nights.NightNews
import be.jonathancasters.boardgames.nights.NightPlanned
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.people.clearNames
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionalEventListener
import tools.jackson.databind.json.JsonMapper
import java.time.Clock
import java.time.Duration
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** Decides who hears what. */
@Component
class Notifier(
    private val devices: NotifiedDevices,
    private val services: PushServices,
    private val messages: Messages,
    private val errands: Errands,
    private val people: People,
    private val games: Games,
    private val nights: GameNights,
    private val sessions: Sessions,
    private val settings: AppSettings,
    private val clock: Clock,
) {
    private val json = JsonMapper()
    private val waiting = ConcurrentHashMap.newKeySet<Any>()

    @TransactionalEventListener
    fun tell(news: NightNews) {
        when (news) {
            is NightPlanned -> errands.run { invite(news.night, news.night.guests) }
            is NightChanged -> errands.run { tellChange(news.before, news.after) }
            is NightCancelled -> errands.run { tell(news.night, news.night.expected) { messages.cancelled(news.night, people.owner().firstName, it) } }
            is GuestAnswered -> onceAfter(settings.push.answerDelay, news) { tellAnswer(news) }
        }
    }

    private fun invite(night: GameNight, guests: List<Guest>) = tell(night, guests.map { it.friend }) { messages.invited(night, people.owner().firstName, it) }

    private fun tellChange(before: GameNight, after: GameNight) {
        val (known, new) = after.guests.partition { before.isFor(it.friend) }
        invite(after, new)
        when {
            before.date != after.date -> tell(after, known.map { it.friend }) { messages.moved(before, after, it) }
            before.time != after.time || before.place != after.place -> tell(after, after.expected.filter(before::isFor)) { messages.changed(after, it) }
        }
    }

    private fun tellAnswer(news: GuestAnswered) {
        val night = nights.find(news.nightId) ?: return
        val answer = night.answerOf(news.friend) ?: return
        val name = clearNames(people.all())[news.friend.id] ?: return
        tell(night, listOf(people.owner())) { messages.answered(night, news.friend.id, name, answer, it) }
    }

    /** Nobody hears about an evening that is over, also not when their phone was off until then. */
    private fun tell(night: GameNight, who: List<Person>, message: (Locale) -> Message) {
        val ids = who.map { it.id }
        val timeLeft = Duration.between(clock.instant(), HomeCalendar.startOf(night.date.plusDays(1)))
        if (!timeLeft.isPositive) return
        devices.all().filter { it.person.id in ids && Topic.NIGHTS in it.topics }.forEach { send(message(it.language.locale), it, timeLeft) }
    }

    /** Once a day, so that a pile of new games is one message. Who came by since then saw them already. */
    @Scheduled(cron = "\${app.new-games-news}", zone = "Europe/Brussels")
    fun tellNewGames() {
        errands.run {
            val now = clock.instant()
            val added = games.addedBetween(devices.newsUntil(now) ?: (now - A_DAY), now)
            val lastVisits = sessions.lastVisits()
            devices.all().filter { !it.person.isOwner && Topic.NEW_GAMES in it.topics }.forEach { device ->
                val unseen = added.filterValues { lastVisits.getValue(device.person.id) < it }.keys.toList()
                if (unseen.isNotEmpty()) send(messages.added(unseen, device.language.locale), device, A_DAY)
            }
        }
    }

    /** After a moment, so that there is time to lock the phone. */
    fun test(device: NotifiedDevice) = onceAfter(settings.push.testDelay, device.id) { send(messages.test(device.language.locale), device, A_MOMENT) }

    /** Asking again while it waits changes nothing, so nobody can keep the others waiting. */
    private fun onceAfter(delay: Duration, what: Any, errand: () -> Unit) {
        if (waiting.add(what)) errands.run(delay) { waiting.remove(what); errand() }
    }

    private fun send(message: Message, device: NotifiedDevice, keptFor: Duration) {
        if (services.send(json.writeValueAsBytes(message), device.address, message.subject, keptFor) == Delivery.DEVICE_GONE) devices.forget(device)
    }

    private companion object {
        val A_DAY: Duration = Duration.ofDays(1)
        val A_MOMENT: Duration = Duration.ofMinutes(5)
    }
}
