import java.util.zip.ZipFile

plugins {
    alias(libs.plugins.shadow)
}

dependencies {
    "compileOnly"(libs.paper.api)

    // Все внутренние модули упаковываются в один JAR.
    listOf(
        "war-core", "war-api", "war-database", "war-integrations", "war-nations",
        "war-economy", "war-companies", "war-industry", "war-research", "war-weapons",
        "war-vehicles", "war-logistics", "war-contracts", "war-politics",
        "war-territories", "war-events", "war-resourcepack",
    ).forEach { "implementation"(project(":$it")) }

    "testImplementation"(libs.paper.api)
    "testImplementation"(libs.mockbukkit)
}

tasks.named<ProcessResources>("processResources") {
    // Стандартные конфигурации хранятся в корневой папке config/.
    from(rootProject.file("config"))
    val pluginVersion = project.version.toString()
    inputs.property("version", pluginVersion)
    filesMatching("plugin.yml") {
        expand("version" to pluginVersion)
    }
}

val releaseDirectory = rootProject.layout.buildDirectory.dir("libs")

tasks.shadowJar {
    archiveFileName.set("WarIndustry.jar")
    destinationDirectory.set(releaseDirectory)
    // INCLUDE нужен, чтобы mergeServiceFiles объединял META-INF/services (Flyway).
    duplicatesStrategy = DuplicatesStrategy.INCLUDE
    mergeServiceFiles()
    filesNotMatching("META-INF/services/**") {
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    }
    relocate("com.zaxxer.hikari", "dev.warindustry.libs.hikari")
    // Эти библиотеки уже есть на сервере Paper.
    dependencies {
        exclude(dependency("org.slf4j:.*"))
    }
}

val verifyJar by tasks.registering {
    group = "verification"
    description = "Проверяет содержимое build/libs/WarIndustry.jar"
    dependsOn(tasks.shadowJar)
    val jarFile = releaseDirectory.map { it.file("WarIndustry.jar") }
    doLast {
        val required = listOf(
            "plugin.yml",
            "config.yml",
            "database.yml",
            "integrations.yml",
            "db/migration/V1__foundation.sql",
            "dev/warindustry/paper/WarIndustryPlugin.class",
            "dev/warindustry/core/command/WarCommand.class",
            "dev/warindustry/database/Database.class",
            "dev/warindustry/integrations/nuclear/NuclearIntegration.class",
            "org/sqlite/JDBC.class",
            "org/postgresql/Driver.class",
            "org/flywaydb/core/Flyway.class",
            "dev/warindustry/libs/hikari/HikariDataSource.class",
        )
        ZipFile(jarFile.get().asFile).use { zip ->
            val missing = required.filter { zip.getEntry(it) == null }
            check(missing.isEmpty()) { "В WarIndustry.jar отсутствуют: $missing" }
        }
        logger.lifecycle("WarIndustry.jar проверен: ${required.size} обязательных файлов на месте.")
    }
}

tasks.named("assemble") { dependsOn(tasks.shadowJar) }
tasks.named("check") { dependsOn(verifyJar) }
tasks.named<Jar>("jar") { archiveClassifier.set("thin") }
