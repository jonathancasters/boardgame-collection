package be.jonathancasters.boardgames.nights

import be.jonathancasters.boardgames.games.OtherGame
import be.jonathancasters.boardgames.games.OtherGames
import be.jonathancasters.boardgames.ids
import be.jonathancasters.boardgames.oneAtATime
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.people.personMapper
import be.jonathancasters.boardgames.rangeOrNull
import be.jonathancasters.boardgames.toDb
import org.springframework.context.ApplicationEventPublisher
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.sql.Types
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

@Repository
class GameNights(private val db: JdbcClient, private val otherGames: OtherGames, private val clock: Clock, private val news: ApplicationEventPublisher) {

    /** The first one first. */
    fun all(): List<GameNight> {
        val guests = db.sql("select n.night_id, n.answer, p.* from night_guests n join people p on p.id = n.person_id order by lower(p.name)")
            .query { row, number -> row.getLong("night_id") to Guest(personMapper.mapRow(row, number) as Friend, row.getString("answer")?.let(Answer::valueOf)) }
            .list().groupBy({ it.first }, { it.second })
        val votes = db.sql(
            """
            select g.night_id, g.game_id, array(select person_id from night_votes v where v.night_id = g.night_id and v.game_id = g.game_id) as people
            from night_games g order by g.added_at, g.game_id
            """,
        ).query { row, _ -> row.getLong("night_id") to (row.getLong("game_id") to row.ids("people")) }
            .list().groupBy({ it.first }, { it.second })
        val chosen = db.sql("select night_id, game_id from night_games where chosen").query { row, _ -> row.getLong("night_id") to row.getLong("game_id") }.list().groupBy({ it.first }, { it.second })
        val links = db.sql("select * from linked_games").query { row, _ ->
            LinkedGame(row.getInt("bgg_id"), row.getString("name"), row.rangeOrNull("min_players", "max_players"), row.rangeOrNull("min_playtime", "max_playtime"), row.getBigDecimal("complexity"))
        }.list().associateBy { it.bggId }
        val brought = db.sql("select n.night_id, n.game_id, n.linked_to, p.* from night_games n join people p on p.id = n.brought_by")
            .query { row, number -> row.getLong("night_id") to (row.getLong("game_id") to Brought(personMapper.mapRow(row, number) as Friend, links[row.getInt("linked_to")])) }
            .list().groupBy({ it.first }, { it.second })
        return db.sql("select * from game_nights order by held_on, starts_at nulls last, id").query { row, _ ->
            val id = row.getLong("id")
            GameNight(
                id = id,
                date = row.getObject("held_on", LocalDate::class.java),
                time = row.getObject("starts_at", LocalTime::class.java),
                place = row.getString("place"),
                note = row.getString("note"),
                guests = guests[id].orEmpty(),
                votes = votes[id].orEmpty().toMap(),
                chosen = chosen[id].orEmpty().toSet(),
                brought = brought[id].orEmpty().toMap(),
            )
        }.list()
    }

    fun find(id: Long): GameNight? = all().find { it.id == id }

    fun upcomingFor(person: Person, today: LocalDate): List<GameNight> = all().filter { it.isFor(person) && !it.date.isBefore(today) }

    /** The same night again within a few seconds is a double tap. */
    @Transactional
    fun plan(details: NightDetails): Long {
        db.oneAtATime()
        val justPlanned = db.sql("select id from game_nights where created_at > :recently").param("recently", (clock.instant() - DOUBLE_TAP).toDb()).query(Long::class.java).list()
        all().find { it.id in justPlanned && it.details == details }?.let { return it.id }
        val id = db.sql("insert into game_nights (held_on, starts_at, place, note, created_at) values (:date, :time, :place, :note, :now) returning id")
            .details(details).param("now", clock.instant().toDb()).query(Long::class.java).single()
        details.guestIds.forEach { invite(id, it) }
        news.publishEvent(NightPlanned(find(id)!!))
        return id
    }

    /** Who could come on Friday may be away on Saturday, so another day asks everybody again. */
    @Transactional
    fun change(night: GameNight, details: NightDetails) {
        db.oneAtATime()
        val id = night.id
        // Cancelled in the meantime
        val before = find(id) ?: return
        db.sql("update game_nights set held_on = :date, starts_at = :time, place = :place, note = :note where id = :id").details(details).param("id", id).update()
        listOf("night_votes" to "person_id not in (select id from people where is_owner) and", "night_guests" to "").forEach { (table, onlyGuests) ->
            db.sql("delete from $table where night_id = :id and $onlyGuests person_id not in (:guests)").param("id", id).param("guests", details.guestIds).update()
        }
        db.sql("delete from night_games where night_id = :id and brought_by not in (:guests)").param("id", id).param("guests", details.guestIds).update()
        otherGames.forgetUnplayed()
        details.guestIds.forEach { invite(id, it) }
        if (details.date != before.date) db.sql("update night_guests set answer = null where night_id = :id").param("id", id).update()
        news.publishEvent(NightChanged(before, find(id)!!))
    }

    @Transactional
    fun cancel(id: Long) {
        db.oneAtATime()
        val night = find(id) ?: return
        db.sql("delete from game_nights where id = :id").param("id", id).update()
        otherGames.forgetUnplayed()
        news.publishEvent(NightCancelled(night))
    }

    /** A game that was sold in the meantime is not shown, so it takes no place. */
    @Transactional
    fun propose(night: GameNight, gameId: Long) {
        db.oneAtATime()
        db.sql(
            """
            insert into night_games (night_id, game_id, added_at) select :night, :game, :now
            where :most > (select count(*) from night_games n join collection_items c on c.game_id = n.game_id where n.night_id = :night and c.status <> 'SOLD')
            on conflict do nothing
            """,
        ).param("night", night.id).param("game", gameId).param("now", clock.instant().toDb()).param("most", GameNight.MOST_GAMES).update()
    }

    fun choose(night: GameNight, gameId: Long, chosen: Boolean) {
        db.sql("update night_games set chosen = :chosen where night_id = :night and game_id = :game").param("chosen", chosen).param("night", night.id).param("game", gameId).update()
    }

    /** When somebody else would have brought it but stays at home, this friend does. Without a link, an earlier one stays. */
    fun bring(night: GameNight, game: OtherGame, friend: Friend, link: LinkedGame?) {
        if (link != null) remember(link)
        db.sql(
            """
            insert into night_games (night_id, game_id, added_at, brought_by, linked_to) values (:night, :game, :now, :friend, :link)
            on conflict (night_id, game_id) do update set brought_by = excluded.brought_by, linked_to = coalesce(excluded.linked_to, night_games.linked_to)
            """,
        ).param("night", night.id).param("game", game.id).param("now", clock.instant().toDb()).param("friend", friend.id).param("link", link?.bggId, Types.INTEGER).update()
    }

    /** Other evenings can have the same game, so what comes from an address alone does not replace what BoardGameGeek said. */
    private fun remember(link: LinkedGame) {
        db.sql(
            """
            insert into linked_games values (:id, :name, :fewest, :most, :shortest, :longest, :complexity)
            on conflict (bgg_id) do update set name = excluded.name, min_players = excluded.min_players, max_players = excluded.max_players,
                min_playtime = excluded.min_playtime, max_playtime = excluded.max_playtime, complexity = excluded.complexity
            where :hasFacts
            """,
        ).param("id", link.bggId).param("name", link.name).param("fewest", link.players?.first).param("most", link.players?.last)
            .param("shortest", link.playtime?.first).param("longest", link.playtime?.last).param("complexity", link.complexity).param("hasFacts", link.hasFacts).update()
    }

    @Transactional
    fun withdraw(night: GameNight, gameId: Long) {
        db.oneAtATime()
        db.sql("delete from night_games where night_id = :night and game_id = :game").param("night", night.id).param("game", gameId).update()
        otherGames.forgetUnplayed()
    }

    /** Nothing happens when the owner took this person off the night in the meantime. */
    @Transactional
    fun answer(night: GameNight, friend: Friend, answer: Answer) {
        val isNew = db.sql("update night_guests set answer = :answer where night_id = :night and person_id = :person and answer is distinct from :answer")
            .param("answer", answer.name).param("night", night.id).param("person", friend.id).update() == 1
        if (isNew) news.publishEvent(GuestAnswered(night, friend, answer))
    }

    @Transactional
    fun vote(night: GameNight, person: Person, gameId: Long, up: Boolean) {
        db.oneAtATime()
        // The owner may have cancelled the night, or taken this person off it
        if (find(night.id)?.isFor(person) != true) return
        val sql =
            if (up) "insert into night_votes (night_id, game_id, person_id) select night_id, game_id, :person from night_games where night_id = :night and game_id = :game on conflict do nothing"
            else "delete from night_votes where night_id = :night and game_id = :game and person_id = :person"
        db.sql(sql).param("night", night.id).param("game", gameId).param("person", person.id).update()
    }

    private fun invite(id: Long, guest: Long) {
        db.sql("insert into night_guests (night_id, person_id) values (:night, :guest) on conflict do nothing").param("night", id).param("guest", guest).update()
    }

    private fun JdbcClient.StatementSpec.details(details: NightDetails) =
        param("date", details.date).param("time", details.time).param("place", details.place).param("note", details.note)

    private companion object {
        val DOUBLE_TAP: Duration = Duration.ofSeconds(10)
    }
}
