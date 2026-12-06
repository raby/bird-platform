plugins {
    alias(libs.plugins.kotlin.spring)
    alias(libs.plugins.spring.boot)
}

dependencies {
    implementation(libs.spring.boot.starter.webmvc)
    implementation(libs.spring.boot.starter.actuator)
    implementation(libs.spring.boot.starter.jdbc)
    implementation(libs.spring.modulith.starter.core)
    // Jackson 3 throughout: Boot's JsonMapper serves HTTP and is the ObjectMapper the contexts inject for
    // outbox and event payloads (java.time is built in). Only the species context's Elasticsearch
    // client still brings Jackson 2, which it maps its own documents with.
    implementation(libs.jackson3.module.kotlin)
    // Boot 4 runs Flyway on startup only with its Flyway starter (flyway-core alone no longer does).
    implementation(libs.spring.boot.starter.flyway)
    implementation(libs.arrow.core) // the permits saga branches on bookings' Either<BookingError, Booking>

    runtimeOnly(libs.postgresql)
    runtimeOnly(libs.flyway.database.postgresql)

    implementation(project(":shared:domain"))
    implementation(project(":shared:infra"))
    implementation(project(":contexts:identity"))
    implementation(project(":contexts:observations"))
    implementation(project(":contexts:species"))
    implementation(project(":contexts:reserves"))
    implementation(project(":contexts:bookings"))
    implementation(project(":contexts:expeditions"))
    implementation(project(":contexts:surveys"))
    implementation(project(":contexts:permits"))
    implementation(project(":contexts:notifications"))
    implementation(project(":contexts:integrations:ebird"))
    implementation(project(":contexts:integrations:taxonomy"))

    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.spring.modulith.starter.test)
    testImplementation(libs.archunit.junit5)
    testImplementation(libs.mockk)
    testImplementation(libs.assertk)
}

// A fixed name for the runnable jar, so the Dockerfile copies it without knowing the version.
tasks.bootJar {
    archiveFileName.set("bird-platform.jar")
}
