package be.jonathancasters.boardgames.games

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import be.jonathancasters.boardgames.bgg.Kinds
import be.jonathancasters.boardgames.ids
import be.jonathancasters.boardgames.intOrNull
import be.jonathancasters.boardgames.longOrNull
import be.jonathancasters.boardgames.oneAtATime
import be.jonathancasters.boardgames.rangeOrNull
import be.jonathancasters.boardgames.texts
import be.jonathancasters.boardgames.toDb
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.sql.ResultSet
import java.time.Clock
import java.time.Instant
import java.time.OffsetDateTime

@Repository
class Games(private val db: JdbcClient, private val otherGames: OtherGames, private val clock: Clock) {

    fun all(): List<Game> = db.sql(SELECT_GAMES).query { row, _ -> gameFrom(row) }.list()

    fun find(id: Long): Game? =
        db.sql("$SELECT_GAMES where g.id = :id").param("id", id).query { row, _ -> gameFrom(row) }.optional().orElse(null)

    fun findOnShelf(id: Long): Game? = find(id)?.takeIf { it.isOnShelf }

    /** Base games on the shelf, with when they came. */
    fun addedBetween(from: Instant, to: Instant): Map<Game, Instant> {
        val added = db.sql("select game_id, added_at from collection_items where added_at > :from and added_at <= :to").param("from", from.toDb()).param("to", to.toDb())
            .query { row, _ -> row.getLong("game_id") to row.getObject("added_at", OffsetDateTime::class.java).toInstant() }.list().toMap()
        return all().filter { it.isOnShelf && it.baseGameId == null && it.id in added }.associateWith { added.getValue(it.id) }
    }

    fun findByBggId(bggId: Int?): Game? =
        db.sql("$SELECT_GAMES where g.bgg_id = :id").param("id", bggId).query { row, _ -> gameFrom(row) }.optional().orElse(null)

    fun findByCode(code: String): Game? =
        db.sql("$SELECT_GAMES where g.code = :code").param("code", code).query { row, _ -> gameFrom(row) }.optional().orElse(null)

    fun expansionsOf(gameId: Long): List<Game> =
        db.sql("$SELECT_GAMES where g.base_game_id = :id order by lower(g.name)").param("id", gameId)
            .query { row, _ -> gameFrom(row) }.list()

    @Transactional
    fun add(details: GameDetails, baseGameId: Long? = null, playedElsewhere: Long? = null): Either<GameProblem, Long> = either {
        db.oneAtATime()
        ensure(findByBggId(details.bggId) == null) { GameProblem.BGG_TAKEN }
        bringingHome(details, playedElsewhere) {
            val id = insert(details, baseGameId)
            db.sql("insert into collection_items (game_id, status, added_at) values (:id, 'OWNED', :now)")
                .param("id", id).param("now", clock.instant().toDb()).update()
            saveTags(id, details)
            id
        }
    }

    @Transactional
    fun change(id: Long, details: GameDetails): Either<GameProblem, Long> = either {
        db.oneAtATime()
        ensure(findByBggId(details.bggId).let { it == null || it.id == id }) { GameProblem.BGG_TAKEN }
        bringingHome(details, null) {
            save(id, details)
            saveTags(id, details)
            id
        }
    }

    /** When the owner played this game elsewhere before, its plays and score move to the game on the shelf. */
    private fun bringingHome(details: GameDetails, chosen: Long?, saveGame: () -> Long): Long {
        val elsewhere = playedElsewhere(details, chosen)
        elsewhere.forEach { db.sql("update games set bgg_id = null where id = :id").param("id", it).update() }
        return saveGame().also { id -> elsewhere.forEach { moveTo(id, it) } }
    }

    /** More than one when it was logged twice, once by name and once by its page on BoardGameGeek. */
    private fun playedElsewhere(details: GameDetails, chosen: Long?): List<Long> {
        val games = otherGames.all()
        fun hasSameName(game: OtherGame) = game.bggId == null && isSame(game.name, null, details.name, details.bggId)
        return games.filter { it.id == chosen || (it.bggId != null && it.bggId == details.bggId) || hasSameName(it) }
            .ifEmpty { listOfNotNull(games.find { isSame(it.name, it.bggId, details.name, details.bggId) }) }
            // Of two scores, the first one stays
            .sortedByDescending { it.id == chosen }.map { it.id }
    }

    /** A play of an expansion is a play of its base game, with that expansion. */
    private fun moveTo(id: Long, elsewhere: Long) {
        listOf(
            "insert into play_expansions (play_id, expansion_id) select p.id, g.id from plays p, games g where p.game_id = :elsewhere and g.id = :id and g.is_expansion",
            "update plays set game_id = (select coalesce(base_game_id, id) from games where id = :id) where game_id = :elsewhere",
            "update games set lowest_wins = (select lowest_wins from games where id = :elsewhere) where id = (select coalesce(base_game_id, id) from games where id = :id) and lowest_wins is null",
            "update ratings set game_id = :id where game_id = :elsewhere and person_id not in (select person_id from ratings where game_id = :id)",
            "delete from ratings where game_id = :elsewhere",
            "insert into night_games (night_id, game_id, added_at, chosen) select night_id, :id, added_at, chosen from night_games where game_id = :elsewhere and exists (select from games where id = :id and not is_expansion) on conflict do nothing",
            "insert into night_votes (night_id, game_id, person_id) select v.night_id, :id, v.person_id from night_votes v join night_games n on n.night_id = v.night_id and n.game_id = :id where v.game_id = :elsewhere on conflict do nothing",
            "delete from games where id = :elsewhere",
        ).forEach { db.sql(it).param("id", id).param("elsewhere", elsewhere).update() }
    }

    private fun insert(details: GameDetails, baseGameId: Long?): Long =
        db.sql(
            """
            insert into games (base_game_id, name, min_players, max_players, min_playtime, max_playtime, complexity, bgg_id, description, rules_video, languages, created_at)
            values (:base, :name, :min, :max, :shortest, :longest, :complexity, :bgg, :description, :video, :languages, :now) returning id
            """,
        ).param("base", baseGameId).details(details).param("now", clock.instant().toDb()).query(Long::class.java).single()

    private fun save(id: Long, details: GameDetails) {
        db.sql(
            """
            update games set name = :name, min_players = :min, max_players = :max,
                min_playtime = :shortest, max_playtime = :longest, complexity = :complexity, bgg_id = :bgg, description = :description,
                rules_video = :video, languages = :languages
            where id = :id
            """,
        ).details(details).param("id", id).update()
    }

    @Transactional
    fun setStatus(id: Long, status: Status, withExpansions: Boolean) {
        db.sql(
            """
            update collection_items set status = :status
            where game_id = :id or (:withExpansions and game_id in (select id from games where base_game_id = :id))
            """,
        ).param("status", status.name).param("id", id).param("withExpansions", withExpansions).update()
    }

    /** Plays, scores and expansions block this. What says something about now goes along: who has it, who wants to play it, and its place on a game night. */
    fun delete(id: Long): Either<GameProblem, Unit> =
        Either.catchOrThrow<DataIntegrityViolationException, Unit> {
            db.sql("delete from games where id = :id").param("id", id).update()
        }.mapLeft { GameProblem.IN_USE }

    private fun saveTags(id: Long, details: GameDetails) {
        db.sql("delete from game_tags where game_id = :id").param("id", id).update()
        details.tagIds.forEach { db.sql("insert into game_tags (game_id, tag_id) values (:id, :tag)").param("id", id).param("tag", it).update() }
    }

    private fun JdbcClient.StatementSpec.details(details: GameDetails) = this
        .param("name", details.name)
        .param("min", details.players?.first)
        .param("max", details.players?.last)
        .param("shortest", details.playtime?.first)
        .param("longest", details.playtime?.last)
        .param("complexity", details.complexity)
        .param("bgg", details.bggId)
        .param("description", details.description)
        .param("video", details.rulesVideo)
        .param("languages", details.languages.map { it.name }.toTypedArray())

    private fun gameFrom(row: ResultSet): Game {
        return Game(
            id = row.getLong("id"),
            code = row.getString("code"),
            baseGameId = row.longOrNull("base_game_id"),
            status = Status.valueOf(row.getString("status")),
            details = GameDetails(
                name = row.getString("name"),
                players = row.rangeOrNull("min_players", "max_players"),
                playtime = row.rangeOrNull("min_playtime", "max_playtime"),
                complexity = row.getBigDecimal("complexity"),
                bggId = row.intOrNull("bgg_id"),
                tagIds = row.ids("tag_ids"),
                description = row.getString("description"),
                rulesVideo = row.getString("rules_video"),
                languages = row.texts("languages").map(BoxLanguage::valueOf).toSet(),
            ),
            kinds = Kinds(row.texts("categories").toSet(), row.texts("mechanisms").toSet()),
        )
    }

    private companion object {
        const val SELECT_GAMES = """
            select g.*, c.status,
                array(select tag_id from game_tags t where t.game_id = g.id) as tag_ids,
                coalesce(o.categories, '{}') as categories, coalesce(o.mechanisms, '{}') as mechanisms
            from games g join collection_items c on c.game_id = g.id left join bgg_opinions o on o.bgg_id = g.bgg_id
        """
    }
}
