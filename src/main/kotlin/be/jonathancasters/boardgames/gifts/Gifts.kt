package be.jonathancasters.boardgames.gifts

import be.jonathancasters.boardgames.longOrNull
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.toDb
import be.jonathancasters.boardgames.wishes.Wish
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.time.Clock

/** What a friend is going to give. Without a wish, the owner has it by now or does not want it any more. */
data class Gift(val id: Long, val wishId: Long?, val name: String)

@Repository
class Gifts(private val db: JdbcClient, private val clock: Clock) {

    fun of(friend: Friend): List<Gift> = db.sql("select id, wish_id, name from gifts where person_id = :person order by created_at, id").param("person", friend.id)
        .query { row, _ -> Gift(row.getLong("id"), row.longOrNull("wish_id"), row.getString("name")) }.list()

    /** By anybody, the number of the wish. */
    fun taken(): Set<Long> = db.sql("select wish_id from gifts where wish_id is not null").query(Long::class.java).list().filterNotNull().toSet()

    /** False when somebody else was first, or the wish has gone. */
    fun choose(friend: Friend, wish: Wish): Boolean {
        db.sql("insert into gifts (person_id, wish_id, name, created_at) select :person, id, name, :now from wishes where id = :wish for key share on conflict (wish_id) do nothing")
            .param("person", friend.id).param("wish", wish.id).param("now", clock.instant().toDb()).update()
        return of(friend).any { it.wishId == wish.id }
    }

    fun leave(friend: Friend, id: Long) {
        db.sql("delete from gifts where id = :id and person_id = :person").param("id", id).param("person", friend.id).update()
    }
}
