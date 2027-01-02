import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    kotlin("jvm") version "2.4.21"
    kotlin("plugin.spring") version "2.4.21"
    id("org.springframework.boot") version "4.2.1"
}

group = "be.jonathancasters"
version = "1.11.1"

kotlin {
    jvmToolchain((findProperty("javaVersion") as String? ?: "25").toInt())
    compilerOptions {
        freeCompilerArgs.add("-Xjsr305=strict")
    }
}

dependencies {
    implementation(platform(SpringBootPlugin.BOM_COORDINATES))
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-thymeleaf")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("io.arrow-kt:arrow-core:2.4.0")
    implementation("com.google.zxing:core:3.5.4")
    implementation("net.coobird:thumbnailator:0.4.21")
    runtimeOnly("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")

    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-starter-security-test")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation(kotlin("test-junit5"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    // The specs decide which scenarios need a test
    inputs.dir("openspec")
}

// Mutation testing changes the code in small ways and checks that a test notices.
// Run it with ./gradlew mutationTest, the report is build/reports/mutation/index.html.
val pitest: Configuration by configurations.creating

dependencies {
    pitest("org.pitest:pitest-command-line:1.31.1")
    pitest("org.pitest:pitest-junit5-plugin:1.2.3")
}

tasks.register<JavaExec>("mutationTest") {
    group = "verification"
    description = "Checks the tests by changing the code"
    dependsOn(tasks.testClasses)
    val code = sourceSets.main.get().output
    val tests = sourceSets.test.get()
    val report = layout.buildDirectory.dir("reports/mutation").get().asFile
    val classPathFile = layout.buildDirectory.file("mutation-classpath.txt").get().asFile
    val testClassPath = tests.runtimeClasspath
    classpath = pitest
    mainClass = "org.pitest.mutationtest.commandline.MutationCoverageReport"
    doFirst {
        classPathFile.writeText((testClassPath + pitest).joinToString("\n"))
    }
    args(
        "--classPathFile", classPathFile.path,
        "--mutableCodePaths", code.classesDirs.joinToString(","),
        "--sourceDirs", "src/main/kotlin",
        "--targetClasses", findProperty("mutate") ?: "be.jonathancasters.boardgames.*",
        "--excludedClasses", "*.ApplicationKt",
        "--targetTests", "be.jonathancasters.boardgames.*",
        "--excludedTestClasses", "*.SpecCoverageTest,*.TextFilesTest",
        "--avoidCallsTo", "kotlin.jvm.internal",
        "--threads", findProperty("mutationThreads") ?: "4",
        "--timeoutConst", "20000",
        "--timestampedReports", "false",
        "--outputFormats", "HTML,XML",
        "--reportDir", report.path,
    )
}

tasks.jar {
    enabled = false
}
