package be.jonathancasters.boardgames.plays

import be.jonathancasters.boardgames.ids
import be.jonathancasters.boardgames.intOrNull
import be.jonathancasters.boardgames.numbersOrNull
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.people.personMapper
import be.jonathancasters.boardgames.toDb
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.sql.ResultSet
import java.sql.Types
import java.time.Clock
import java.time.Duration
import java.time.LocalDate

@Repository
class Plays(private val db: JdbcClient, private val clock: Clock) {

    /** For base games and for expansions. */
    fun summaries(): Map<Long, PlaySummary> =
        db.sql(
            """
            select played.game_id, sum(times) as count, max(played_on) as last from (
                select game_id, times, played_on from plays
                union all
                select e.expansion_id, p.times, p.played_on from plays p join play_expansions e on e.play_id = p.id
            ) played group by played.game_id
            """,
        ).query { row, _ ->
            row.getLong("game_id") to PlaySummary(row.getInt("count"), row.getObject("last", LocalDate::class.java))
        }.list().toMap()

    fun all(): List<Play> = db.sql(SELECT_PLAYS).query { row, _ -> playFrom(row) }.list()

    fun of(gameId: Long): List<Play> =
        db.sql("$SELECT_PLAYS where p.game_id = :game order by p.played_on desc, p.id desc")
            .param("game", gameId).query { row, _ -> playFrom(row) }.list()

    fun find(id: Long): Play? =
        db.sql("$SELECT_PLAYS where p.id = :id").param("id", id).query { row, _ -> playFrom(row) }.optional().orElse(null)

    /** The same play again within a few seconds is a double tap. Locking the game keeps two taps apart. */
    @Transactional
    fun add(gameId: Long, details: PlayDetails): Long {
        db.sql("select id from games where id = :game for update").param("game", gameId).query(Long::class.java).single()
        val justAdded = db.sql("$SELECT_PLAYS where p.game_id = :game and p.created_at > :recently order by p.id desc")
            .param("game", gameId).param("recently", (clock.instant() - DOUBLE_TAP).toDb())
            .query { row, _ -> playFrom(row) }.list().find { it.details == details && it.result == null }
        return justAdded?.id ?: insert(gameId, details)
    }

    private fun insert(gameId: Long, details: PlayDetails): Long {
        val id = db.sql("insert into plays (game_id, played_on, times, place, minutes, created_at) values (:game, :date, :times, :place, :minutes, :now) returning id")
            .param("game", gameId).param("date", details.date).param("times", details.times)
            .param("place", details.place).param("minutes", details.minutes).param("now", clock.instant().toDb()).query(Long::class.java).single()
        saveExtras(id, gameId, details)
        return id
    }

    @Transactional
    fun change(play: Play, details: PlayDetails) {
        db.sql("update plays set played_on = :date, times = :times, place = :place, minutes = :minutes, was_without_owner = was_without_owner and :nobody where id = :id")
            .param("nobody", details.playerIds.isEmpty())
            .param("date", details.date).param("times", details.times).param("place", details.place).param("minutes", details.minutes).param("id", play.id).update()
        db.sql("delete from play_expansions where play_id = :id").param("id", play.id).update()
        db.sql("delete from play_players where play_id = :id").param("id", play.id).update()
        saveExtras(play.id, play.gameId, details)
        val result = play.result.let { if (it is Competed && it.standings.keys != details.playerIds) Ranking(lowestWins(play.gameId) == true).among(details.playerIds, it, play.others) else it }
        saveResult(play.id, result, play.others)
    }

    /** False when the highest score wins, and null when nobody said it yet. */
    fun lowestWins(gameId: Long): Boolean? =
        db.sql("select lowest_wins from games where id = :game and lowest_wins is not null").param("game", gameId).query(Boolean::class.java).optional().orElse(null)

    /** People play against a game like this one. */
    fun isCooperative(gameId: Long): Boolean =
        db.sql(
            """
            select exists (select from mechanics m where m.code = 'COOPERATIVE' and (
                exists (select from games g where g.id = :game and g.mechanic_id = m.id)
                or exists (select from game_extra_mechanics e where e.game_id = :game and e.mechanic_id = m.id)))
            """,
        ).param("game", gameId).query(Boolean::class.java).single()

    @Transactional
    fun finish(play: Play, ended: Ended) {
        saveResult(play.id, ended.result, ended.others)
        if (ended.lowestWins != null && ended.lowestWins != lowestWins(play.gameId)) {
            db.sql("update games set lowest_wins = :lowest where id = :game").param("lowest", ended.lowestWins).param("game", play.gameId).update()
            rankAgain(play.gameId, Ranking(ended.lowestWins))
        }
    }

    /** With others at the table, the winner never followed from the points. */
    private fun rankAgain(gameId: Long, ranking: Ranking) = of(gameId).filter { it.others == 0 }.forEach { play ->
        (play.result as? Competed)?.let { ranking.rank(it, play.others).getOrNull() }?.let { saveResult(play.id, it, play.others) }
    }

    private fun saveResult(id: Long, result: PlayResult?, others: Int) {
        val (competed, together) = result as? Competed to result as? Together
        db.sql("update plays set outcome = :outcome, shared_points = :points, others = :others, others_won = :won where id = :id").param("id", id)
            .param("outcome", competed?.let { COMPETED } ?: together?.let { "${it.ending}$TOGETHER" }, Types.VARCHAR)
            .param("points", together?.points, Types.INTEGER).param("others", others).param("won", competed?.othersWon ?: 0).update()
        db.sql("update play_players set finish = null, points = null, finish_given = false where play_id = :id").param("id", id).update()
        competed?.standings?.forEach { (player, standing) ->
            db.sql("update play_players set finish = :place, points = :points, finish_given = :given where play_id = :id and person_id = :player").param("id", id).param("player", player)
                .param("place", standing.place, Types.INTEGER).param("points", standing.points, Types.INTEGER).param("given", standing.isGiven).update()
        }
    }

    fun delete(id: Long) {
        db.sql("delete from plays where id = :id").param("id", id).update()
    }

    fun photoOf(playId: Long): Photo? =
        db.sql("select image from play_photos where play_id = :play").param("play", playId)
            .query { row, _ -> Photo.stored(row.getBytes("image")) }.optional().orElse(null)

    fun addPhoto(playId: Long, photo: Photo) {
        db.sql(
            """
            insert into play_photos (play_id, image, added_at) values (:play, :image, :now)
            on conflict (play_id) do update set image = excluded.image, added_at = excluded.added_at
            """,
        ).param("play", playId).param("image", photo.jpeg).param("now", clock.instant().toDb()).update()
    }

    fun removePhoto(playId: Long) {
        db.sql("delete from play_photos where play_id = :play").param("play", playId).update()
    }

    fun peopleByLastPlay(): List<Person> =
        db.sql(
            """
            select person.* from people person
            left join play_players pp on pp.person_id = person.id left join plays p on p.id = pp.play_id
            group by person.id order by max(p.played_on) desc nulls last, person.is_owner desc, lower(person.name)
            """,
        ).query(personMapper).list()

    private fun saveExtras(id: Long, gameId: Long, details: PlayDetails) {
        details.expansionIds.forEach { expansion ->
            db.sql("insert into play_expansions (play_id, expansion_id) select :id, id from games where id = :expansion and base_game_id = :game")
                .param("id", id).param("expansion", expansion).param("game", gameId).update()
        }
        details.playerIds.forEach { player ->
            db.sql("insert into play_players (play_id, person_id) select :id, id from people where id = :player")
                .param("id", id).param("player", player).update()
        }
    }

    private fun playFrom(row: ResultSet): Play {
        return Play(
            id = row.getLong("id"),
            gameId = row.getLong("game_id"),
            details = PlayDetails(row.getObject("played_on", LocalDate::class.java), row.getInt("times"), row.ids("expansions"), row.ids("players"), row.getString("place"), row.intOrNull("minutes")),
            photoAddedAt = row.getTimestamp("photo_added_at")?.toInstant(),
            wasWithoutOwner = row.getBoolean("was_without_owner"),
            others = row.getInt("others"),
            result = row.getString("outcome")?.let { resultFrom(it, row) },
        )
    }

    private fun resultFrom(outcome: String, row: ResultSet): PlayResult =
        if (outcome != COMPETED) Together(Ending.valueOf(outcome.removeSuffix(TOGETHER)), row.intOrNull("shared_points"))
        else Competed(row.ids("players").zip(standingsFrom(row)).toMap(), row.getInt("others_won"))

    private fun standingsFrom(row: ResultSet): List<Standing> {
        val given = row.ids("given")
        return row.ids("players").zip(row.numbersOrNull("finishes").zip(row.numbersOrNull("scores"))) { player, (place, points) -> Standing(place, points, player in given) }
    }

    private companion object {
        val DOUBLE_TAP: Duration = Duration.ofSeconds(10)
        const val COMPETED = "COMPETED"
        const val TOGETHER = "_TOGETHER"
        const val SELECT_PLAYS = """
            select p.*,
                array(select expansion_id from play_expansions e where e.play_id = p.id) as expansions,
                array(select person_id from play_players pp where pp.play_id = p.id order by person_id) as players,
                array(select finish from play_players pp where pp.play_id = p.id order by person_id) as finishes,
                array(select points from play_players pp where pp.play_id = p.id order by person_id) as scores,
                array(select person_id from play_players pp where pp.play_id = p.id and finish_given) as given,
                (select added_at from play_photos f where f.play_id = p.id) as photo_added_at
            from plays p
        """
    }
}
