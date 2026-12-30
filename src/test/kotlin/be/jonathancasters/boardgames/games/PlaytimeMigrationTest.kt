package be.jonathancasters.boardgames.games

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Covers
import org.flywaydb.core.Flyway
import org.springframework.beans.factory.annotation.Autowired
import javax.sql.DataSource
import kotlin.test.Test
import kotlin.test.assertEquals

class PlaytimeMigrationTest : AppTest() {
    @Autowired
    lateinit var dataSource: DataSource

    @Test
    @Covers("game-collection / Known before")
    fun `a playtime from before ranges is kept`() {
        val schema = "migration_${ProcessHandle.current().pid()}"
        fun migrateTo(version: String) = Flyway.configure().dataSource(dataSource).schemas(schema).cleanDisabled(false).target(version).load()
        try {
            migrateTo("14").migrate()
            db.sql("insert into $schema.games (name, playtime_minutes, created_at) values ('Azul', 45, now()), ('Root', null, now())").update()
            migrateTo("15").migrate()
            val playtimes = db.sql("select name, min_playtime, max_playtime from $schema.games order by name")
                .query { row, _ -> listOf(row.getString(1), row.getObject(2), row.getObject(3)) }.list()
            assertEquals(listOf(listOf("Azul", 45, 45), listOf("Root", null, null)), playtimes)
        } finally {
            migrateTo("15").clean()
        }
    }
}
