package be.jonathancasters.boardgames

import be.jonathancasters.boardgames.access.Invites
import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.Owner
import be.jonathancasters.boardgames.people.People
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.people.PersonName
import arrow.core.getOrElse
import arrow.core.flatMap
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.games.Labels
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.testcontainers.postgresql.PostgreSQLContainer
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

const val OWNER_USERNAME = "jonathan"
const val OWNER_PASSWORD = "a long test password"

/** A clock that tests can move, so nothing depends on today's date. */
class TestClock : Clock() {
    private val start: Instant = Instant.parse("2027-01-10T19:00:00Z")
    private var now = start

    fun reset() { now = start }
    fun forward(duration: Duration) { now += duration }

    override fun instant(): Instant = now
    override fun getZone(): ZoneId = ZoneOffset.UTC
    override fun withZone(zone: ZoneId): Clock = fixed(now, zone)
}

@TestConfiguration
class TestClockConfig {
    @Bean
    @Primary
    fun testClock() = TestClock()
}

/** Runs the whole app against a real PostgreSQL, and starts every test with only the owner in it. */
@SpringBootTest(
    properties = [
        "app.owner.username=$OWNER_USERNAME",
        "app.owner.password=$OWNER_PASSWORD",
        "app.owner.name=Jonathan",
        "app.public-url=https://games.example.com",
        "app.behind-proxy=true",
        "app.visitor-header=X-Real-IP",
        "app.plays-count-from=2027-01-01",
        "app.campaigns-refresh=-",
        "app.covers-refresh=-",
        "app.visits-cleanup=-",
        "app.translations-refresh=-",
        "app.new-games-news=-",
        "app.push.test-delay=0s",
        "app.push.answer-delay=0s",
        "app.deepl.key=test-key:fx",
        "app.bgg-token=test-token",
        "app.bgg-pause=0s",
    ],
)
@AutoConfigureMockMvc
@Import(TestClockConfig::class)
abstract class AppTest {
    @Autowired lateinit var mvc: MockMvc
    @Autowired lateinit var db: JdbcClient
    @Autowired lateinit var clock: TestClock
    @Autowired lateinit var people: People
    @Autowired lateinit var invites: Invites
    @Autowired lateinit var games: Games
    @Autowired lateinit var labels: Labels

    @BeforeEach
    fun startClean() {
        clock.reset()
        listOf("new_games_news", "bgg_opinions", "visits", "stopwatch", "gifts", "covers", "translations", "wishes", "campaigns", "loans", "play_interest", "game_nights", "plays", "ratings", "games where is_expansion", "games", "sessions", "invites", "people where not is_owner").forEach { db.sql("delete from $it").update() }
        db.sql("update people set name = 'Jonathan'").update()
    }

    val owner: Owner get() = people.owner()

    fun friend(name: String = "Anna"): Friend = PersonName.of(name).flatMap { people.add(it) }.getOrElse { error("$it") }.also(invites::replaceFor)

    fun tokenOf(person: Person): String = invites.of(person.id)!!.token

    fun tag(name: String): Long = labels.all().single { it.names.english == name }.id

    fun game(details: GameDetails): Long = games.add(details).getOrElse { error("$it") }

    fun game(name: String = "Azul"): Long = game(GameDetails(name))

    /** As if BoardGameGeek said so. */
    fun filed(game: Long, categories: Set<String> = emptySet(), mechanisms: Set<String> = emptySet()) {
        db.sql("update games set bgg_id = coalesce(bgg_id, 900000 + id) where id = :id").param("id", game).update()
        db.sql("insert into bgg_opinions (bgg_id, asked_at, categories, mechanisms) select bgg_id, :now, :categories, :mechanisms from games where id = :id")
            .param("id", game).param("now", clock.instant().toDb()).param("categories", categories.toTypedArray()).param("mechanisms", mechanisms.toTypedArray()).update()
    }

    fun expansion(base: Long, name: String): Long = games.add(GameDetails(name), base).getOrElse { error("$it") }

    /** A browser without any cookies. */
    fun browser() = Browser(mvc)

    fun browserOf(friend: Person) = browser().apply { post("/i/${tokenOf(friend)}") }

    fun ownerBrowser() = browser().apply { post("/login", "username" to OWNER_USERNAME, "password" to OWNER_PASSWORD) }

    companion object {
        /** Set TEST_DB_URL to use a database that is already running instead of Docker. */
        private val runningDatabase: String? = System.getenv("TEST_DB_URL")
        /** Mutation testing runs several test processes at once, so each one gets its own tables. */
        private val schema = "test_${ProcessHandle.current().pid()}"
        private val container by lazy { PostgreSQLContainer("postgres:18").apply { start() } }

        @JvmStatic
        @DynamicPropertySource
        fun database(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url") { runningDatabase?.let { "$it?currentSchema=$schema" } ?: container.jdbcUrl }
            if (runningDatabase != null) registry.add("spring.flyway.default-schema") { schema }
            registry.add("app.gamefound-url") { FakeGamefound.address }
            registry.add("app.deepl.urls") { FakeDeepL.addresses.joinToString(",") }
            registry.add("app.push.services") { "${FakePushService.address},https://*.push.apple.com" }
            registry.add("app.bgg-url") { FakeBgg.address }
            registry.add("app.bgg-pictures-url") { "${FakeBgg.address}/pictures" }
            registry.add("spring.datasource.username") { if (runningDatabase != null) "postgres" else container.username }
            registry.add("spring.datasource.password") { if (runningDatabase != null) "postgres" else container.password }
        }
    }
}
