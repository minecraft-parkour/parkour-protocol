plugins {
    id("java-library")
    id("com.gradleup.shadow") version "9.4.1" apply false
}

subprojects {
    plugins.apply("java-library")

    group = "com.mcpk.protocol"
    version = "1.0.0-SNAPSHOT"

    repositories {
        mavenCentral()
    }

    dependencies {
        compileOnlyApi("org.jspecify:jspecify:1.0.0")
        compileOnly("org.projectlombok:lombok:1.18.46")
        annotationProcessor("org.projectlombok:lombok:1.18.46")
    }

    // Default to a Java 8 toolchain to ensure compatibility with minecraft 1.8.
    // Modules needing a newer version override this in their own build file.
    java {
        toolchain {
            languageVersion = JavaLanguageVersion.of(8)
        }
    }

    // The plain-Java library modules are published as Maven artifacts so consumers can depend on them.
    if (name in listOf("core", "client-common", "server-common", "server-bukkit", "server-minestom")) {
        plugins.apply("maven-publish")
        extensions.configure<PublishingExtension> {
            publications.create<MavenPublication>("mavenJava") {
                from(components["java"])
            }
        }
    }
}
