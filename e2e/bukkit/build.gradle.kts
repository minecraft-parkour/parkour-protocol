import xyz.jpenilla.runpaper.task.RunServer

plugins {
    java
    id("xyz.jpenilla.run-paper") version "3.0.2"
}

repositories {
    // Only the library under test comes from Maven Local, everything else from Central.
    mavenLocal {
        content { includeGroup("org.mcpk.protocol") }
    }
    maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
    mavenCentral()
}

// The standalone ParkourProtocol plugin, i.e. the published server-bukkit jar with core and server-common shaded in.
val protocolPlugin = configurations.create("protocolPlugin") {
    isTransitive = false
}

dependencies {
    // The plugin is compiled against the oldest API, like server-bukkit, so one jar runs on every test server.
    compileOnly("org.bukkit:bukkit:1.8.8-R0.1-SNAPSHOT")
    compileOnly("org.mcpk.protocol:server-bukkit:${property("protocolVersion")}")
    protocolPlugin("org.mcpk.protocol:server-bukkit:${property("protocolVersion")}")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(8)
}

// The scenario every e2e server sends and every e2e mod checks.
sourceSets.main {
    java.srcDir("../shared/src/main/java")
}

// One server per client under test: Forge 1.8.9 joins 1.8.8, and Fabric joins the Paper build of the
// same Minecraft version (26.1.2, 26.3). Each runs in its own directory under run/.
val servers = mapOf("1.8.8" to 8, "26.1.2" to 25, "26.3" to 25)

servers.forEach { (minecraftVersion, javaVersion) ->
    tasks.register<RunServer>("runServer_" + minecraftVersion.replace('.', '_')) {
        group = "e2e"
        description = "Runs a Paper $minecraftVersion server with ParkourProtocol and the e2e plugin."
        minecraftVersion(minecraftVersion)
        runDirectory = layout.projectDirectory.dir("run/$minecraftVersion")
        javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(javaVersion) }
        pluginJars(tasks.jar.flatMap { it.archiveFile })
        pluginJars(protocolPlugin)

        val dir = runDirectory.get().asFile
        doFirst {
            dir.mkdirs()
            // Dev clients are not authenticated. Written only once, so manual edits survive.
            val properties = dir.resolve("server.properties")
            if (!properties.exists()) {
                properties.writeText("online-mode=false\nwhite-list=false\nspawn-protection=0\ngamemode=creative\n")
            }
            // 1.8.8 ignores the eula system property that run-paper sets.
            dir.resolve("eula.txt").writeText("eula=true\n")
        }
    }
}

// The default runServer task is replaced by the version-specific ones above.
tasks.named("runServer") { enabled = false }
