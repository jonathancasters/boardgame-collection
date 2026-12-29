package be.jonathancasters.boardgames

import org.springframework.boot.SpringApplication
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.context.ApplicationListener
import org.springframework.context.annotation.Bean
import java.time.Clock

@SpringBootApplication
@ConfigurationPropertiesScan
class Application {
    @Bean
    fun clock(): Clock = Clock.systemUTC()
}

fun main(args: Array<String>) {
    val application = SpringApplication(Application::class.java)
    application.addListeners(
        ApplicationListener<ApplicationEnvironmentPreparedEvent> { checkSettings(it.environment::getProperty) },
    )
    application.run(*args)
}
