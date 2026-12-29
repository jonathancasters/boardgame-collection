package be.jonathancasters.boardgames.people

import be.jonathancasters.boardgames.AppSettings
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.stereotype.Component

/** The owner is the first person. A later rename in the app wins over the name in the settings. */
@Component
class OwnerSetup(private val people: People, private val settings: AppSettings) : ApplicationRunner {
    override fun run(args: ApplicationArguments) {
        if (people.owner() == null) people.add(settings.owner.name.trim(), isOwner = true)
    }
}
