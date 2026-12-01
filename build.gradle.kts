plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.spring) apply false
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.spring.dependency.management) apply false
}

// Read once from the version catalogue (gradle/libs.versions.toml), where Dependabot updates them.
val kotlinVersion = libs.versions.kotlin.get()
val springBootVersion = libs.versions.spring.boot.get()

allprojects {
    group = "com.digitalbluebird"
    version = "0.0.1-SNAPSHOT"
}

subprojects {
    apply(plugin = "org.jetbrains.kotlin.jvm")
    apply(plugin = "io.spring.dependency-management")

    repositories {
        mavenCentral()
    }

    extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension> {
        jvmToolchain(21)
        compilerOptions {
            freeCompilerArgs.add("-Xjsr305=strict")
        }
    }

    configure<io.spring.gradle.dependencymanagement.dsl.DependencyManagementExtension> {
        imports {
            // The Spring Boot BOM pins Kotlin's libraries to the version Boot was built with; override it
            // so the standard library always matches the compiler from the version catalogue.
            mavenBom("org.springframework.boot:spring-boot-dependencies:$springBootVersion") {
                bomProperty("kotlin.version", kotlinVersion)
            }
        }
    }

    // Without its own launcher on the test classpath, Gradle 8 runs the tests with the one it bundles,
    // which doesn't match the JUnit 6 engine Spring Boot 4 brings ("OutputDirectoryCreator not
    // available"). The BOM above sets its version, so launcher and engine always match.
    dependencies {
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }
}
