description = "Bukkit/Spigot/Paper platform implementation"

plugins {
    id("com.gradleup.shadow")
}

repositories {
    maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
}

dependencies {
    api(project(":server-common"))

    // Provided by the Bukkit/Spigot/Paper server, so we don't bundle it
    compileOnly("org.bukkit:bukkit:1.8.8-R0.1-SNAPSHOT")
}

tasks.processResources {
    // Without it, Gradle considers plugin.yml up to date after a version change and keeps the old version.
    inputs.property("version", version)
    filesMatching("plugin.yml") {
        expand("version" to version)
    }
}

tasks.shadowJar {
    archiveClassifier.set("")
}

tasks.build {
    dependsOn(tasks.shadowJar)
}
