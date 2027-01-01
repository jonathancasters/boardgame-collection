package be.jonathancasters.boardgames.tips

import arrow.core.Either
import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.intOrNull
import be.jonathancasters.boardgames.oneAtATime
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.personMapper
import be.jonathancasters.boardgames.toDb
import be.jonathancasters.boardgames.wishes.Stage
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.Clock

@Repository
class Tips(private val db: JdbcClient, private val clock: Clock) {

    /** The newest first. */
    fun all(): List<Tip> = db.sql(
        """
        select person.*, t.id as tip_id, t.name as game, t.bgg_id, t.reason, t.is_handled
        from tips t join people person on person.id = t.person_id order by t.created_at desc, t.id desc
        """,
    ).query(mapper).list()

    fun open(): List<Tip> = all().filterNot { it.isHandled }

    fun of(friend: Friend): List<Tip> = all().filter { it.from.id == friend.id }

    @Transactional
    fun tell(friend: Friend, form: TipForm, onShelf: List<Game>): Either<TipProblem, Unit> {
        db.oneAtATime()
        val mine = of(friend)
        return form.toDetails(onShelf, mine).map { details -> if (mine.none { it.isRepeatedBy(details) }) add(friend, details) }
    }

    private fun add(friend: Friend, details: TipDetails) {
        db.sql("insert into tips (person_id, name, bgg_id, reason, created_at) values (:person, :name, :bgg, :reason, :now)")
            .param("person", friend.id).param("name", details.name).param("bgg", details.bggId).param("reason", details.reason)
            .param("now", clock.instant().toDb()).update()
    }

    /** A friend can only take back what they told themselves. */
    fun withdraw(friend: Friend, id: Long) {
        db.sql("delete from tips where id = :id and person_id = :person").param("id", id).param("person", friend.id).update()
    }

    fun dismiss(id: Long): Boolean =
        db.sql("update tips set is_handled = true where id = :id and not is_handled").param("id", id).update() == 1

    /** Puts it with the games to look into, once. */
    @Transactional
    fun take(id: Long): Boolean = dismiss(id) && db.sql(
        """
        insert into wishes (name, bgg_id, stage, shops, tip_id, created_at)
        select name, bgg_id, :stage, '{}', id, :now from tips where id = :id
        """,
    ).param("stage", Stage.TO_LOOK_INTO.name).param("now", clock.instant().toDb()).param("id", id).update() == 1

    private companion object {
        val mapper = RowMapper { row, number ->
            Tip(
                id = row.getLong("tip_id"),
                from = personMapper.mapRow(row, number) as Friend,
                details = TipDetails(row.getString("game"), row.intOrNull("bgg_id"), row.getString("reason")),
                isHandled = row.getBoolean("is_handled"),
            )
        }
    }
}
