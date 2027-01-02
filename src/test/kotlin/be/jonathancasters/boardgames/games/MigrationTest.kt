package be.jonathancasters.boardgames.games

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import javax.sql.DataSource
import kotlin.test.Test
import kotlin.test.assertEquals
import org.flywaydb.core.Flyway
import org.springframework.beans.factory.annotation.Autowired

/** What happens to data from before a change. */
class MigrationTest : AppTest() {
    @Autowired
    lateinit var dataSource: DataSource

    private val schema = "migration_${ProcessHandle.current().pid()}"

    private fun migrating(from: String, to: String, before: () -> Unit, after: () -> Unit) {
        fun flyway(version: String) = Flyway.configure().dataSource(dataSource).schemas(schema).cleanDisabled(false).target(version).load()
        try {
            flyway(from).migrate()
            before()
            flyway(to).migrate()
            after()
        } finally {
            flyway(to).clean()
        }
    }

    private fun run(sql: String) = db.sql(sql).update()

    private fun rows(sql: String): List<List<Any?>> =
        db.sql(sql).query { row, _ -> (1..row.metaData.columnCount).map(row::getObject) }.list()

    @Test
    @Covers("game-collection / Known before")
    fun `a playtime from before ranges is kept`() = migrating(
        "14", "15",
        before = {
            run("insert into $schema.games (name, playtime_minutes, created_at) values ('Azul', 45, now()), ('Root', null, now())")
            run("insert into $schema.games (name, base_game_id, playtime_minutes, created_at) select 'Azul: Mosaic', id, 30, now() from $schema.games where name = 'Azul'")
        },
        after = {
            assertEquals(listOf(listOf("Azul", 45, 45), listOf("Azul: Mosaic", 30, 30), listOf("Root", null, null)), rows("select name, min_playtime, max_playtime from $schema.games order by name"))
        },
    )

    @Test
    fun `games and their labels stay when the mechanics go`() = migrating(
        "37", "38",
        before = {
            run("insert into $schema.games (name, mechanic_id, bgg_id, created_at) select 'Azul', min(id), 7, now() from $schema.mechanics")
            run("insert into $schema.game_extra_mechanics select g.id, m.id from $schema.games g, $schema.mechanics m")
            run("insert into $schema.game_tags select g.id, min(t.id) from $schema.games g, $schema.tags t group by g.id")
            run("insert into $schema.bgg_opinions (bgg_id, score, asked_at) values (7, 7.7, now())")
        },
        after = {
            assertEquals(listOf(listOf<Any?>("Azul", 1L)), rows("select name, count(tag_id) from $schema.games join $schema.game_tags on game_id = id group by name"))
            assertEquals(listOf(listOf<Any?>(true, null)), rows("select asked_at < now() - interval '1 year', mechanisms from $schema.bgg_opinions"))
        },
    )

    @Test
    @Covers("game-collection / Own labels")
    fun `better labels leave alone what the owner changed or uses`() = migrating(
        "31", "32",
        before = {
            run("update $schema.mechanics set name_en = 'Rolling' where name_en = 'Dice'")
            run("update $schema.mechanics set name_en = 'Haggling', name_nl = 'Sjacheren' where name_en = 'Auction and bidding'")
            run("update $schema.mechanics set name_en = 'Who is it?', explanation_nl = 'Wie is de spion?' where name_en = 'Social deduction'")
            run("insert into $schema.mechanics (name_en, name_nl, explanation_en) values ('Sets', 'Setjes verzamelen', 'My own words'), ('Dexterity', null, null)")
            run("insert into $schema.games (name, mechanic_id, created_at) select 'Wingspan', id, now() from $schema.mechanics where name_en = 'Engine building'")
            run("insert into $schema.game_extra_mechanics select g.id, m.id from $schema.games g, $schema.mechanics m where m.name_en = 'Tableau building'")
            run("insert into $schema.game_tags select g.id, t.id from $schema.games g, $schema.tags t where t.name_en in ('Experts', 'Two players')")
            run("update $schema.tags set name_en = 'Loud', name_nl = 'Luid' where name_en = 'Party'")
            run("delete from $schema.tags where name_en = 'Family'")
        },
        after = {
            fun mechanic(code: String) = rows("select name_en, name_nl, explanation_en, explanation_nl from $schema.mechanics where code = '$code'").single()
            val dice = listOf<Any?>("You roll or draw and make the best of it, or dare to go on.", "Je gooit of trekt en maakt er het beste van, of durft nog verder te gaan.")
            assertEquals(listOf<Any?>("Rolling", "Dobbelstenen") + dice, mechanic("DICE"))
            assertEquals("Haggling", mechanic("AUCTIONS").first())
            assertEquals(listOf<Any?>("Who is it?", "Wie is de spion?"), mechanic("BLUFFING").let { listOf(it.first(), it.last()) })
            assertEquals(listOf<Any?>("Sets", "Setjes verzamelen", "My own words", null), mechanic("SETS"))
            assertEquals(listOf<Any?>("Dexterity", null, "You stack, flick or balance, so a steady hand helps."), mechanic("DEXTERITY").take(3))
            assertEquals(listOf(listOf<Any?>("Tableau building")), rows("select name_en from $schema.mechanics m join $schema.game_extra_mechanics e on e.mechanic_id = m.id"))
            assertEquals(listOf(listOf<Any?>("Experts"), listOf<Any?>("Just the two of us")), rows("select name_en from $schema.tags t join $schema.game_tags g on g.tag_id = t.id order by 1"))
            val tags = rows("select name_en from $schema.tags").map { it.single() }
            assertEquals(setOf<Any?>("Beginners", "Loud", "Experts", "Just the two of us", "Small children", "A calm evening", "A campaign"), tags.toSet())
        },
    )

    @Test
    @Covers("game-collection / First time")
    fun `a new collection starts with a short list, explained in both languages`() {
        assertEquals(7, labels.all().size)
        labels.all().flatMap { listOf(it.names, it.explanation) }.forEach { assertEquals(2, listOfNotNull(it.english, it.dutch).size, "$it") }
    }
}
