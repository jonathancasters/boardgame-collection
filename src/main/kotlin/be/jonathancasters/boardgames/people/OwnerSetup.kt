package be.jonathancasters.boardgames.people

import arrow.core.getOrElse
import be.jonathancasters.boardgames.AppSettings
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.stereotype.Component

@Component
class OwnerSetup(private val people: People, private val settings: AppSettings) : ApplicationRunner {
    override fun run(args: ApplicationArguments) {
        people.addOwnerIfMissing(PersonName.of(settings.owner.name).getOrElse { error("OWNER_NAME cannot be used: $it") })
    }
}
