package be.jonathancasters.boardgames.notifications

import be.jonathancasters.boardgames.HomeCalendar
import be.jonathancasters.boardgames.access.Sessions
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.nights.Answer
import be.jonathancasters.boardgames.nights.GameNight
import be.jonathancasters.boardgames.nights.Guest
import be.jonathancasters.boardgames.nights.GuestAnswered
import be.jonathancasters.boardgames.nights.NightCancelled
import be.jonathancasters.boardgames.nights.NightChanged
import be.jonathancasters.boardgames.nights.NightNews
import be.jonathancasters.boardgames.nights.NightPlanned
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.people.clearNames
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionalEventListener
import tools.jackson.databind.json.JsonMapper
import java.time.Duration
import java.util.Locale

/** Decides who hears what. */
@Component
class Notifier(
    private val devices: NotifiedDevices,
    private val services: PushServices,
    private val messages: Messages,
    private val errands: Errands,
    private val people: People,
    private val games: Games,
    private val sessions: Sessions,
    private val calendar: HomeCalendar,
) {
    private val json = JsonMapper()

    @TransactionalEventListener
    fun tell(news: NightNews) {
        errands.run {
            when (news) {
                is NightPlanned -> invite(news.night, news.night.guests)
                is NightChanged -> tellChange(news.before, news.after)
                is NightCancelled -> if (!news.night.isOver(calendar.today())) tell(news.night.expected.map { it.id }) { messages.cancelled(news.night, people.owner().firstName, it) }
                is GuestAnswered -> tell(listOf(people.owner().id)) { messages.answered(news.night, news.friend.id, clearNames(people.all())[news.friend.id] ?: news.friend.firstName, news.answer, it) }
            }
        }
    }

    private fun tellChange(before: GameNight, after: GameNight) {
        if (after.isOver(calendar.today())) return
        val (known, new) = after.guests.partition { before.isFor(it.friend) }
        invite(after, new)
        when {
            before.date != after.date -> tell(known.map { it.friend.id }) { messages.moved(before, after, it) }
            before.time != after.time || before.place != after.place -> tell(known.filter { it.answer != Answer.NO }.map { it.friend.id }) { messages.changed(after, it) }
        }
    }

    private fun invite(night: GameNight, guests: List<Guest>) = tell(guests.map { it.friend.id }) { messages.invited(night, people.owner().firstName, it) }

    /** Once a day, so that a pile of new games is one message. Who came by since then saw them already. */
    @Scheduled(cron = "\${app.new-games-news}", zone = "Europe/Brussels")
    fun tellNewGames() {
        errands.run {
            val now = HomeCalendar.atHome(calendar.startOfToday()).withHour(NEWS_HOUR)
            val added = games.addedBetween(now.minusDays(1).toInstant(), now.toInstant())
            val lastVisits = sessions.lastVisits()
            devices.all().filter { !it.person.isOwner && Topic.NEW_GAMES in it.topics }.forEach { device ->
                val unseen = added.filter { (_, addedAt) -> lastVisits[device.person.id]?.isBefore(addedAt) != false }.keys.toList()
                if (unseen.isNotEmpty()) send(messages.added(unseen, device.language.locale), device)
            }
        }
    }

    /** After a moment, so that there is time to lock the phone. */
    fun test(device: NotifiedDevice, after: Duration) = errands.run(after) { send(messages.test(device.language.locale), device) }

    private fun tell(who: List<Long>, message: (Locale) -> Message) =
        devices.all().filter { it.person.id in who && Topic.NIGHTS in it.topics }.forEach { send(message(it.language.locale), it) }

    private fun send(message: Message, device: NotifiedDevice) {
        if (services.send(json.writeValueAsBytes(message), device.address) == Delivery.DEVICE_GONE) devices.forget(device)
    }

    private companion object {
        /** As in the settings of the app. */
        const val NEWS_HOUR = 18
    }
}
