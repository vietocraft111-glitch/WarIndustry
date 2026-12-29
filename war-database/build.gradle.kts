dependencies {
    "api"(project(":war-core"))
    "implementation"(libs.hikari)
    "implementation"(libs.flyway.core)
    "implementation"(libs.flyway.postgresql)
    "runtimeOnly"(libs.postgresql)
    "runtimeOnly"(libs.sqlite)
}
