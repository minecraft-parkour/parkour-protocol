description = "Server-minestom module — Minestom platform implementation"

plugins {
    id("java-library")
}

repositories {
    mavenCentral()
}

dependencies {
    api(project(":server-common"))
    compileOnly("net.minestom:minestom:2026.05.17-1.21.11")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }

    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}
