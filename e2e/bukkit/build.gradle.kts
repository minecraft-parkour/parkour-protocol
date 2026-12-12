import xyz.jpenilla.runpaper.task.RunServer

plugins {
    java
    id("xyz.jpenilla.run-paper") version "3.1.0"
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
    protocolPlugin("org.mcpk.protocol:server-bukkit:${property("protocolVersion")}:plugin")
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
// The "via" server is a modern Paper with ViaVersion, ViaBackwards and ViaRewind, which Forge 1.8.9
// joins to test the plugin channel through Via's protocol translation.
// The "plain" servers have no plugins at all: the backends without the protocol behind the proxies
// in e2e/proxy. They listen on 25567, so they can run next to a server with the protocol on 25565.
data class TestServer(
    val name: String,
    val minecraftVersion: String,
    val javaVersion: Int,
    val via: Boolean = false,
    val plain: Boolean = false,
) {
    val directory = minecraftVersion + (if (via) "-via" else "") + (if (plain) "-plain" else "")
    val port = if (plain) 25567 else 25565
}

val servers = listOf(
    TestServer("1_8_8", "1.8.8", 8),
    TestServer("26_1_2", "26.1.2", 25),
    TestServer("26_3", "26.3", 25),
    TestServer("26_3_via", "26.3", 25, via = true),
    TestServer("1_8_8_plain", "1.8.8", 8, plain = true),
    TestServer("26_3_plain", "26.3", 25, plain = true),
)

val viaVersion = property("viaVersion")
val viaBackwardsVersion = property("viaBackwardsVersion")
val viaRewindVersion = property("viaRewindVersion")

servers.forEach { server ->
    tasks.register<RunServer>("runServer_" + server.name) {
        group = "e2e"
        description = if (server.plain) {
            "Runs a Paper ${server.minecraftVersion} server without plugins on port ${server.port}, a backend without the protocol."
        } else {
            "Runs a Paper ${server.minecraftVersion} server with ParkourProtocol and the e2e plugin" +
                (if (server.via) ", ViaVersion, ViaBackwards and ViaRewind." else ".")
        }
        minecraftVersion(server.minecraftVersion)
        runDirectory = layout.projectDirectory.dir("run/" + server.directory)
        javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(server.javaVersion) }
        if (!server.plain) {
            pluginJars(tasks.jar.flatMap { it.archiveFile })
            pluginJars(protocolPlugin)
        }
        if (server.via) {
            downloadPlugins {
                url("https://github.com/ViaVersion/ViaVersion/releases/download/$viaVersion/ViaVersion-$viaVersion.jar")
                url("https://github.com/ViaVersion/ViaBackwards/releases/download/$viaBackwardsVersion/ViaBackwards-$viaBackwardsVersion.jar")
                url("https://github.com/ViaVersion/ViaRewind/releases/download/$viaRewindVersion/ViaRewind-$viaRewindVersion.jar")
            }
        }

        val dir = runDirectory.get().asFile
        doFirst {
            dir.mkdirs()
            // Dev clients are not authenticated. Written only once, so manual edits survive.
            val properties = dir.resolve("server.properties")
            if (!properties.exists()) {
                properties.writeText(
                    "online-mode=false\nwhite-list=false\nspawn-protection=0\ngamemode=creative\n" +
                        "server-port=${server.port}\nmotd=e2e ${server.directory}\n"
                )
            }
            // 1.8.8 ignores the eula system property that run-paper sets.
            dir.resolve("eula.txt").writeText("eula=true\n")
        }
    }
}

// The default runServer task is replaced by the version-specific ones above.
tasks.named("runServer") { enabled = false }
