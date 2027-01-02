package be.jonathancasters.boardgames.notifications

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.DisposableBean
import org.springframework.stereotype.Component
import java.time.Duration
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit

/** What nobody has to wait for. One at a time, so that a change does not overtake the invitation. */
@Component
class Errands : DisposableBean {
    private val log = LoggerFactory.getLogger(javaClass)
    private val messenger = Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().daemon().name("notifications").factory())

    fun run(after: Duration = Duration.ZERO, errand: () -> Unit): Future<*> = messenger.schedule(
        { runCatching(errand).onFailure { log.error("A notification went wrong", it) } },
        after.toMillis(), TimeUnit.MILLISECONDS,
    )

    /** What was about to go out still goes, when the app restarts for an update. */
    override fun destroy() {
        messenger.shutdown()
        messenger.awaitTermination(5, TimeUnit.SECONDS)
    }
}
