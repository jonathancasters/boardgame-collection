package be.jonathancasters.boardgames.wishes

import be.jonathancasters.boardgames.bgg.Kinds
import be.jonathancasters.boardgames.intOrNull
import be.jonathancasters.boardgames.longOrNull
import be.jonathancasters.boardgames.texts
import be.jonathancasters.boardgames.toDb
import java.sql.ResultSet
import java.time.Clock
import java.time.LocalDate
import java.time.OffsetDateTime
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Repository

@Repository
class Wishes(private val db: JdbcClient, private val clock: Clock) {

    fun all(): List<Wish> = db.sql("select * from wishes order by lower(name)").query { row, _ -> wishFrom(row) }.list()

    fun find(id: Long): Wish? =
        db.sql("select * from wishes where id = :id").param("id", id).query { row, _ -> wishFrom(row) }.optional().orElse(null)

    fun add(details: WishDetails) {
        db.sql(
            """
            insert into wishes (name, bgg_id, base_game_id, stage, expected, note, shops, campaign, campaign_ends, price, created_at)
            values (:name, :bgg, :base, :stage, :expected, :note, :shops, :campaign, :campaignEnds, :price, :now)
            """,
        ).details(details).param("now", clock.instant().toDb()).update()
    }

    fun change(id: Long, details: WishDetails) {
        db.sql(
            """
            update wishes set name = :name, bgg_id = :bgg, base_game_id = :base, stage = :stage,
                expected = :expected, note = :note, shops = :shops, campaign = :campaign, campaign_ends = :campaignEnds, price = :price
            where id = :id
            """,
        ).details(details).param("id", id).update()
    }

    fun move(id: Long, stage: Stage) {
        db.sql("update wishes set stage = :stage where id = :id").param("stage", stage.name).param("id", id).update()
    }

    fun favour(id: Long, isFavourite: Boolean) {
        db.sql("update wishes set is_favourite = :favourite where id = :id").param("favourite", isFavourite).param("id", id).update()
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
        .param("campaign", details.campaign?.link)
        .param("campaignEnds", details.campaignEnds)
        .param("price", details.price)

    /** Nothing as long as they are about the game that stood here before. */
    private fun factsFrom(row: ResultSet): Wish.Facts {
        if (row.getObject("facts_for") == null || row.getObject("facts_for") != row.getObject("bgg_id")) return Wish.Facts()
        val fewest = row.intOrNull("min_players")
        return Wish.Facts(fewest?.let { it..row.getInt("max_players") }, row.getBigDecimal("complexity"), Kinds(row.texts("categories").toSet(), row.texts("mechanisms").toSet()))
    }

    private fun wishFrom(row: ResultSet) = Wish(
        id = row.getLong("id"),
        details = WishDetails(
            name = row.getString("name"),
            bggId = row.intOrNull("bgg_id"),
            baseGameId = row.longOrNull("base_game_id"),
            stage = Stage.valueOf(row.getString("stage")),
            expected = row.getString("expected"),
            note = row.getString("note"),
            shops = row.texts("shops"),
            campaign = row.getString("campaign")?.let { CampaignAddress(it) },
            campaignEnds = row.getObject("campaign_ends", LocalDate::class.java),
            price = row.intOrNull("price"),
        ),
        tipId = row.longOrNull("tip_id"),
        isFavourite = row.getBoolean("is_favourite"),
        facts = factsFrom(row),
    )
}

/** Remembers what Gamefound last said, so the list opens at once and survives a Gamefound that is away. */
@Repository
class Campaigns(private val db: JdbcClient, private val gamefound: Gamefound, private val clock: Clock) {

    fun known(): Map<CampaignAddress, Campaign> =
        db.sql("select * from campaigns").query { row, _ -> CampaignAddress(row.getString("address")!!) to campaignFrom(row) }.list().toMap()

    /** The newest details, or else the last known ones. */
    fun lookUp(address: CampaignAddress): Campaign? = gamefound.find(address)?.also { remember(address, it) } ?: known()[address]

    /** Nothing that the list shows changes after a campaign has ended. */
    @Scheduled(cron = "\${app.campaigns-refresh}")
    fun refreshRunning() {
        val known = known()
        db.sql("select distinct campaign from wishes where campaign is not null").query(String::class.java).list()
            .filterNotNull().map(::CampaignAddress)
            .filter { it.site == CampaignSite.GAMEFOUND }
            .filter { known[it]?.endsAt?.isAfter(clock.instant()) ?: true }
            .forEach(::lookUp)
    }

    private fun remember(address: CampaignAddress, campaign: Campaign) {
        db.sql(
            """
            insert into campaigns (address, name, maker, picture, ends_at) values (:address, :name, :maker, :picture, :ends)
            on conflict (address) do update set name = excluded.name, maker = excluded.maker, picture = excluded.picture, ends_at = excluded.ends_at
            """,
        ).param("address", address.link).param("name", campaign.name).param("maker", campaign.maker).param("picture", campaign.picture)
            .param("ends", campaign.endsAt?.toDb()).update()
    }

    private fun campaignFrom(row: ResultSet) = Campaign(
        name = row.getString("name"),
        maker = row.getString("maker"),
        picture = row.getString("picture"),
        endsAt = row.getObject("ends_at", OffsetDateTime::class.java)?.toInstant(),
    )
}
