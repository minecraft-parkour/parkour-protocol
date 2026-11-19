description = "Minestom platform implementation"

plugins {
    id("java-library")
    id("com.gradleup.shadow")
}

repositories {
    mavenCentral()
}

dependencies {
    api(project(":server-common"))

    // Provided by the runtime server, so we don't bundle it
    compileOnly("net.minestom:minestom:2026.05.17-1.21.11")
    // Minestom ships slf4j at runtime but does not expose it on the compile classpath
    compileOnly("org.slf4j:slf4j-api:2.0.17")
}

tasks.shadowJar {
    archiveClassifier.set("")
}

tasks.build {
    dependsOn(tasks.shadowJar)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }

    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}
