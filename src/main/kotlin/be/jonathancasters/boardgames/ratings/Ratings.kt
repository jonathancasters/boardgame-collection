package be.jonathancasters.boardgames.ratings

import be.jonathancasters.boardgames.games.ComplexityLevel
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.people.personMapper
import be.jonathancasters.boardgames.toDb
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.time.Clock

@Repository
class Ratings(private val db: JdbcClient, private val clock: Clock) {

    fun perGame(): Map<Long, GameRatings> =
        db.sql("select r.game_id, r.score, r.comment, r.felt_complexity, p.* from ratings r join people p on p.id = r.person_id order by r.rated_at desc")
            .query { row, number ->
                row.getLong("game_id") to
                    Rating(personMapper.mapRow(row, number), Opinion(row.getInt("score"), row.getString("comment"), row.getString("felt_complexity")?.let(ComplexityLevel::valueOf)))
            }.list()
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, ratings) -> GameRatings(ratings) }

    fun rate(gameId: Long, person: Person, opinion: Opinion) {
        db.sql(
            """
            insert into ratings (game_id, person_id, score, comment, felt_complexity, rated_at) values (:game, :person, :score, :comment, :felt, :now)
            on conflict (game_id, person_id) do update
                set score = excluded.score, comment = excluded.comment, felt_complexity = excluded.felt_complexity, rated_at = excluded.rated_at
            """,
        ).param("game", gameId).param("person", person.id)
            .param("score", opinion.score).param("comment", opinion.comment).param("felt", opinion.felt?.name)
            .param("now", clock.instant().toDb()).update()
    }

    fun remove(gameId: Long, person: Person) {
        db.sql("delete from ratings where game_id = :game and person_id = :person")
            .param("game", gameId).param("person", person.id).update()
    }

    fun countOf(friend: Friend): Int =
        db.sql("select count(*) from ratings where person_id = :person").param("person", friend.id).query(Int::class.java).single()

    fun removeAllOf(friend: Friend) {
        db.sql("delete from ratings where person_id = :person").param("person", friend.id).update()
    }
}
