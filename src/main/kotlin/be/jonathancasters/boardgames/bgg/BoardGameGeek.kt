package be.jonathancasters.boardgames.bgg

import arrow.core.Either
import arrow.core.flatMap
import arrow.core.left
import arrow.core.raise.either
import arrow.core.right
import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.cleanLine
import be.jonathancasters.boardgames.forSearch
import java.io.IOException
import java.io.InputStream
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse.BodyHandlers
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

/** Busy is only for guests, who have to wait for each other. */
enum class BggProblem { NO_ANSWER, UNREADABLE, TOKEN_REFUSED, BUSY }

/** The most that one request may ask for. */
const val MOST_GAMES_AT_ONCE = 20

private const val MOST_RESULTS = 10
private const val MOST_TRIES = 3
private const val MOST_BYTES = 20_000_000
private val possibleToken = Regex("[\\x21-\\x7E]+")

/** Reads from https://boardgamegeek.com/wiki/page/BGG_XML_API2. Everything is kept for a day, to ask as little as possible. */
@Component
class BoardGameGeek(private val settings: AppSettings, clock: Clock) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val client = HttpClient.newBuilder().connectTimeout(settings.bggTimeout).followRedirects(HttpClient.Redirect.NEVER).build()
    private val searches = Kept<Pair<String, Boolean>, List<Int>>(clock)
    private val known = Kept<Int, BggGame>(clock)

    /** So that guests who type never ask more than BoardGameGeek can take. */
    private val guestTurns = Semaphore(2)

    private val token = settings.bggToken.trim()

    /** Without a token, BoardGameGeek does not answer. */
    val isOn = possibleToken.matches(token)

    init {
        if (!isOn && token.isNotEmpty()) log.warn("The token of BoardGameGeek has strange characters, so it is not used. Store it again with server/secrets.sh bgg")
    }

    /** The best known games or expansions with this name, or the one at this address. */
    fun search(typed: String, expansions: Boolean, forGuest: Boolean = false): Either<BggProblem, List<BggGame>> {
        val name = typed.cleanLine().take(100)
        if (name.isEmpty()) return emptyList<BggGame>().right()
        BggPage.from(typed)?.let { page -> return games(listOf(page.bggId), forGuest) }
        return either {
            val ids = searches.get(name.forSearch() to expansions) ?: closest(name, expansions, forGuest).bind().also { searches.keep(name.forSearch() to expansions, it) }
            games(ids, forGuest).bind().filter { it.isExpansion == expansions }.sortedByDescending { it.raters }.take(MOST_RESULTS)
        }
    }

    fun find(id: Int): Either<BggProblem, BggGame?> = games(listOf(id)).map { it.firstOrNull() }

    fun games(ids: List<Int>, forGuest: Boolean = false): Either<BggProblem, List<BggGame>> {
        val missing = ids.filter { known.get(it) == null }
        val asked = if (missing.isEmpty()) Unit.right() else
            ask("thing?stats=1&id=${missing.take(MOST_GAMES_AT_ONCE).joinToString(",")}", forGuest, ::gamesIn).map { found -> found.forEach { known.keep(it.id, it) } }
        return asked.map { ids.mapNotNull(known::get) }
    }

    /** Null when the picture is gone, or stands somewhere else than all others. */
    fun picture(address: String): Either<BggProblem, ByteArray?> {
        if (!address.startsWith("${settings.bggPicturesUrl}/")) return null.right()
        return send(HttpRequest.newBuilder(URI(address))).mapLeft { BggProblem.NO_ANSWER }
            .flatMap { if (it.status == 429 || it.status >= 500) BggProblem.NO_ANSWER.left() else it.body.takeIf { _ -> it.status == 200 }.right() }
    }

    /** The name itself first, then what starts with it. Short names come first, because those of sequels and extras are longer. */
    private fun closest(name: String, expansions: Boolean, forGuest: Boolean): Either<BggProblem, List<Int>> {
        val type = if (expansions) "boardgameexpansion" else "boardgame"
        val wanted = name.forSearch()
        return ask("search?type=$type&query=${URLEncoder.encode(name, Charsets.UTF_8)}", forGuest, ::namesIn).map { names ->
            names.sortedWith(compareBy({ !it.name.forSearch().startsWith(wanted) }, { it.name.length }, { it.id }))
                .map { it.id }.distinct().take(MOST_GAMES_AT_ONCE)
        }
    }

    private fun <T> ask(question: String, forGuest: Boolean, read: (ByteArray) -> T): Either<BggProblem, T> {
        if (!forGuest) return answerTo(question, MOST_TRIES, read)
        if (!guestTurns.tryAcquire(2, TimeUnit.SECONDS)) return BggProblem.BUSY.left()
        return try {
            answerTo(question, tries = 1, read)
        } finally {
            guestTurns.release()
        }
    }

    private fun <T> answerTo(question: String, tries: Int, read: (ByteArray) -> T): Either<BggProblem, T> {
        val request = HttpRequest.newBuilder(URI("${settings.bggUrl}/xmlapi2/$question")).header("Authorization", "Bearer $token")
        return answerTo(request, triesLeft = tries).flatMap { body ->
            Either.catch { read(body) }.mapLeft {
                log.warn("Cannot read the answer of BoardGameGeek to {}: {}", question, it.toString())
                BggProblem.UNREADABLE
            }
        }
    }

    private tailrec fun answerTo(request: HttpRequest.Builder, triesLeft: Int): Either<BggProblem, ByteArray> {
        val answer = send(request).fold({ return BggProblem.NO_ANSWER.left() }, { it })
        when (answer.status) {
            200 -> return answer.body.right()
            401, 403 -> {
                log.warn("BoardGameGeek refuses the token, see https://boardgamegeek.com/applications")
                return BggProblem.TOKEN_REFUSED.left()
            }
            202, 429, 500, 502, 503 -> if (triesLeft == 1) return BggProblem.NO_ANSWER.left()
            else -> return BggProblem.NO_ANSWER.left()
        }
        Thread.sleep(settings.bggPause)
        return answerTo(request, triesLeft - 1)
    }

    private class Answer(val status: Int, val body: ByteArray)

    private fun send(request: HttpRequest.Builder): Either<IOException, Answer> = Either.catchOrThrow<IOException, Answer> {
        val response = client.send(request.timeout(settings.bggTimeout).build(), BodyHandlers.ofInputStream())
        val body = response.body().use(::readInTime)
        if (body.size > MOST_BYTES) throw IOException("Too large")
        Answer(response.statusCode(), body)
    }.onLeft { log.info("No answer from BoardGameGeek: {}", it.toString()) }

    /** The timeout of a request only counts until the answer starts. */
    private fun readInTime(answer: InputStream): ByteArray = try {
        CompletableFuture.supplyAsync { answer.readNBytes(MOST_BYTES + 1) }.get(settings.bggTimeout.toMillis(), TimeUnit.MILLISECONDS)
    } catch (problem: TimeoutException) {
        throw IOException("The answer stopped halfway", problem)
    } catch (problem: ExecutionException) {
        throw IOException("The answer broke off", problem)
    }
}

/** A small memory that forgets after a day, or when it is full. */
private class Kept<K : Any, V : Any>(private val clock: Clock) {
    private val values = object : LinkedHashMap<K, Pair<Instant, V>>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, Pair<Instant, V>>) = size > 500
    }

    @Synchronized
    fun get(key: K): V? = values[key]?.takeIf { (since) -> since > clock.instant() - Duration.ofDays(1) }?.second

    @Synchronized
    fun keep(key: K, value: V) {
        values.remove(key)
        values[key] = clock.instant() to value
    }
}
