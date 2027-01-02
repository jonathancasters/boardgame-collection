package be.jonathancasters.boardgames.notifications

import be.jonathancasters.boardgames.access.sha256
import be.jonathancasters.boardgames.language.Language
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.people.personMapper
import be.jonathancasters.boardgames.texts
import be.jonathancasters.boardgames.toDb
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.sql.ResultSet
import java.time.Clock

/** For the owner, [NIGHTS] is who answers his invitations. */
enum class Topic { NIGHTS, NEW_GAMES }

data class NotifiedDevice(val id: String, val person: Person, val address: PushAddress, val topics: Set<Topic>, private val languageOfDevice: Language) {
    val language get() = person.language ?: languageOfDevice
}

/** A device is the session of somebody who is signed in, so signing out ends it. */
@Repository
class NotifiedDevices(private val db: JdbcClient, private val clock: Clock) {

    fun isFor(person: Person): Boolean = person.isOwner || triesIt(person)

    fun triesIt(person: Person): Boolean = db.sql("select tries_notifications from people where id = :id").param("id", person.id).query(Boolean::class.java).optional().orElse(false)

    @Transactional
    fun letTry(friend: Friend, allowed: Boolean) {
        db.sql("update people set tries_notifications = :allowed where id = :id").param("allowed", allowed).param("id", friend.id).update()
        if (!allowed) db.sql("delete from notified_devices where token_hash in (select token_hash from sessions where person_id = :id)").param("id", friend.id).update()
    }

    /** When somebody else was signed in on this device before, their notifications stop. */
    @Transactional
    fun turnOn(token: String, address: PushAddress, language: Language) {
        db.sql("delete from notified_devices where address = :address and token_hash <> :device").param("address", address.url).param("device", sha256(token)).update()
        db.sql(
            """
            insert into notified_devices (token_hash, address, key, secret, topics, language, created_at)
            select token_hash, :address, :key, :secret, :topics, :language, :now from sessions where token_hash = :device
            on conflict (token_hash) do update set address = excluded.address, key = excluded.key, secret = excluded.secret, language = excluded.language
            """,
        ).param("device", sha256(token)).param("address", address.url).param("key", address.key).param("secret", address.secret)
            .param("topics", Topic.entries.map { it.name }.toTypedArray()).param("language", language.code).param("now", clock.instant().toDb()).update()
    }

    fun choose(token: String, topics: Set<Topic>) {
        db.sql("update notified_devices set topics = :topics where token_hash = :device").param("topics", topics.map { it.name }.toTypedArray()).param("device", sha256(token)).update()
    }

    fun turnOff(token: String) = forget(sha256(token))

    /** Not when the device has another address by now. */
    fun forget(device: NotifiedDevice) {
        db.sql("delete from notified_devices where token_hash = :id and address = :address").param("id", device.id).param("address", device.address.url).update()
    }

    private fun forget(id: String) {
        db.sql("delete from notified_devices where token_hash = :id").param("id", id).update()
    }

    fun find(token: String): NotifiedDevice? = all().find { it.id == sha256(token) }

    fun all(): List<NotifiedDevice> = db.sql(
        """
        select p.*, d.token_hash, d.address, d.key, d.secret, d.topics, d.language as device_language
        from notified_devices d join sessions s on s.token_hash = d.token_hash join people p on p.id = s.person_id
        where s.expires_at > :now and (p.is_owner or p.tries_notifications) order by d.created_at
        """,
    ).param("now", clock.instant().toDb()).query(::deviceFrom).list()

    private fun deviceFrom(row: ResultSet, number: Int) = NotifiedDevice(
        id = row.getString("token_hash"),
        person = personMapper.mapRow(row, number),
        address = PushAddress.of(row.getString("address"), row.getBytes("key"), row.getBytes("secret")),
        topics = row.texts("topics").map(Topic::valueOf).toSet(),
        languageOfDevice = Language.of(row.getString("device_language")) ?: Language.DUTCH,
    )
}
