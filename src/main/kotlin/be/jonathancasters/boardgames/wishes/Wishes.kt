package be.jonathancasters.boardgames.wishes

import be.jonathancasters.boardgames.toDb
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Repository
import java.sql.ResultSet
import java.time.Clock
import java.time.OffsetDateTime

@Repository
class Wishes(private val db: JdbcClient, private val clock: Clock) {

    fun all(): List<Wish> = db.sql("select * from wishes order by lower(name)").query { row, _ -> wishFrom(row) }.list()

    fun find(id: Long): Wish? =
        db.sql("select * from wishes where id = :id").param("id", id).query { row, _ -> wishFrom(row) }.optional().orElse(null)

    fun add(details: WishDetails) {
        db.sql(
            """
            insert into wishes (name, bgg_id, base_game_id, stage, expected, note, shops, campaign, created_at)
            values (:name, :bgg, :base, :stage, :expected, :note, :shops, :campaign, :now)
            """,
        ).details(details).param("now", clock.instant().toDb()).update()
    }

    fun change(id: Long, details: WishDetails) {
        db.sql(
            """
            update wishes set name = :name, bgg_id = :bgg, base_game_id = :base, stage = :stage,
                expected = :expected, note = :note, shops = :shops, campaign = :campaign
            where id = :id
            """,
        ).details(details).param("id", id).update()
    }

    fun remove(id: Long) {
        db.sql("delete from wishes where id = :id").param("id", id).update()
    }

    private fun JdbcClient.StatementSpec.details(details: WishDetails) = this
        .param("name", details.name)
        .param("bgg", details.bggId)
        .param("base", details.baseGameId)
        .param("stage", details.stage.name)
        .param("expected", details.expected)
        .param("note", details.note)
        .param("shops", details.shops.toTypedArray())
        .param("campaign", details.campaign?.path)

    private fun wishFrom(row: ResultSet) = Wish(
        id = row.getLong("id"),
        details = WishDetails(
            name = row.getString("name"),
            bggId = row.getInt("bgg_id").takeUnless { row.wasNull() },
            baseGameId = row.getLong("base_game_id").takeUnless { row.wasNull() },
            stage = Stage.valueOf(row.getString("stage")),
            expected = row.getString("expected"),
            note = row.getString("note"),
            shops = (row.getArray("shops").array as Array<*>).map { it as String },
            campaign = row.getString("campaign")?.let { CampaignAddress(it) },
        ),
    )
}

/** Remembers what Gamefound last said, so the list opens at once and survives a Gamefound that is away. */
@Repository
@EnableScheduling
class Campaigns(private val db: JdbcClient, private val gamefound: Gamefound, private val clock: Clock) {

    fun known(): Map<CampaignAddress, Campaign> =
        db.sql("select * from campaigns").query { row, _ -> CampaignAddress(row.getString("path")!!) to campaignFrom(row) }.list().toMap()

    /** The newest details, or else the last known ones. */
    fun lookUp(address: CampaignAddress): Campaign? = gamefound.find(address)?.also { remember(address, it) } ?: known()[address]

    /** Nothing that the list shows changes after a campaign has ended. */
    @Scheduled(cron = "\${app.campaigns-refresh}")
    fun refreshRunning() {
        val known = known()
        db.sql("select distinct campaign from wishes where campaign is not null").query(String::class.java).list()
            .filterNotNull().map(::CampaignAddress)
            .filter { known[it]?.endsAt?.isAfter(clock.instant()) ?: true }
            .forEach(::lookUp)
    }

    private fun remember(address: CampaignAddress, campaign: Campaign) {
        db.sql(
            """
            insert into campaigns (path, name, maker, picture, starts_at, ends_at) values (:path, :name, :maker, :picture, :starts, :ends)
            on conflict (path) do update set name = excluded.name, maker = excluded.maker, picture = excluded.picture,
                starts_at = excluded.starts_at, ends_at = excluded.ends_at
            """,
        ).param("path", address.path).param("name", campaign.name).param("maker", campaign.maker).param("picture", campaign.picture)
            .param("starts", campaign.startsAt?.toDb()).param("ends", campaign.endsAt?.toDb()).update()
    }

    private fun campaignFrom(row: ResultSet) = Campaign(
        name = row.getString("name"),
        maker = row.getString("maker"),
        picture = row.getString("picture"),
        startsAt = row.getObject("starts_at", OffsetDateTime::class.java)?.toInstant(),
        endsAt = row.getObject("ends_at", OffsetDateTime::class.java)?.toInstant(),
    )
}
