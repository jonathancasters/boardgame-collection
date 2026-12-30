package be.jonathancasters.boardgames

import java.io.File
import java.time.Clock
import kotlin.system.exitProcess
import org.springframework.boot.SpringApplication
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.context.annotation.Bean
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
class Application {
    @Bean
    fun clock(): Clock = Clock.systemUTC()
}

fun main(args: Array<String>) {
    val settings = System.getenv() + secretsIn(File("/run/secrets"))
    val problems = problemsIn(settings)
    if (problems.isNotEmpty()) {
        problems.forEach { System.err.println("Cannot start: $it") }
        exitProcess(1)
    }
    SpringApplication(Application::class.java).apply {
        if (settings["BEHIND_TUNNEL"] == "true") {
            setDefaultProperties(mapOf("server.forward-headers-strategy" to "native"))
        }
    }.run(*args)
}
