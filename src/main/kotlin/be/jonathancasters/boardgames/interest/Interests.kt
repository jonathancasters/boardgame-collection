package be.jonathancasters.boardgames.interest

import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.people.personMapper
import be.jonathancasters.boardgames.plays.PlayCalendar
import be.jonathancasters.boardgames.toDb
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.time.Clock

/** Who would like to play which game, until they play it. */
@Repository
class Interests(private val db: JdbcClient, private val clock: Clock, private val calendar: PlayCalendar) {

    /** For each game, the one who asked first comes first. */
    fun perGame(): Map<Long, List<Person>> =
        db.sql(
            """
            select i.game_id, person.* from play_interest i join people person on person.id = i.person_id
            where not exists (
                select from plays p
                where p.game_id = i.game_id and p.played_on >= i.since and p.created_at > i.created_at and (
                    exists (select from play_players pp where pp.play_id = p.id and pp.person_id = i.person_id)
                    or (person.is_owner and not p.was_without_owner and not exists (select from play_players pp where pp.play_id = p.id))
                )
            )
            order by i.created_at, person.id
            """,
        ).query { row, number -> row.getLong("game_id") to personMapper.mapRow(row, number) }.list().groupBy({ it.first }, { it.second })

    fun show(person: Person, gameId: Long) {
        db.sql(
            """
            insert into play_interest (person_id, game_id, since, created_at) values (:person, :game, :today, :now)
            on conflict (person_id, game_id) do update set since = excluded.since, created_at = excluded.created_at
            """,
        ).param("person", person.id).param("game", gameId).param("today", calendar.today()).param("now", clock.instant().toDb()).update()
    }

    fun withdraw(person: Person, gameId: Long) {
        db.sql("delete from play_interest where person_id = :person and game_id = :game").param("person", person.id).param("game", gameId).update()
    }
}
