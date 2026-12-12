plugins {
    // For javaToolchains, to run each proxy on the Java version it needs.
    `java-base`
    id("xyz.jpenilla.run-velocity") version "3.1.0"
}

// Both proxies listen on localhost:25577 and know two backends from e2e/bukkit:
// "protocol" on 25565 (ParkourProtocol and the e2e plugin) and "plain" on 25567 (no plugins).
// Players join "protocol" first and switch with /server plain and /server protocol.
// The proxies and the backends run in offline mode without forwarding, so dev clients can join.
// The configs are written only once, so manual edits survive.

val velocity = property("velocityVersion").toString()
val bungeeCordBuild = property("bungeeCordBuild").toString()

tasks.runVelocity {
    group = "e2e"
    description = "Runs Velocity in front of runServer_26_3 and runServer_26_3_plain."
    velocityVersion(velocity)
    runDirectory = layout.projectDirectory.dir("run/velocity")
    javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(25) }

    val dir = runDirectory.get().asFile
    doFirst {
        dir.mkdirs()
        val config = dir.resolve("velocity.toml")
        if (!config.exists()) {
            config.writeText(
                """
                config-version = "2.9"
                bind = "0.0.0.0:25577"
                motd = "<gray>e2e Velocity"
                online-mode = false
                player-info-forwarding-mode = "none"

                [servers]
                protocol = "127.0.0.1:25565"
                plain = "127.0.0.1:25567"
                try = ["protocol"]

                [forced-hosts]
                """.trimIndent() + "\n"
            )
        }
    }
}

// BungeeCord has no run-paper plugin (and Waterfall, the fork run-paper has, can no longer download
// its modules such as /server), so it is downloaded from its GitHub releases and run directly.
val bungeeCordJar = layout.buildDirectory.file("bungeecord/BungeeCord-b$bungeeCordBuild.jar")

val downloadBungeeCord by tasks.registering {
    description = "Downloads BungeeCord build $bungeeCordBuild."
    val jar = bungeeCordJar
    outputs.file(jar)
    doLast {
        val file = jar.get().asFile
        file.parentFile.mkdirs()
        uri("https://github.com/SpigotMC/BungeeCord/releases/download/build/b$bungeeCordBuild/BungeeCord.jar")
            .toURL().openStream().use { input -> file.outputStream().use { input.copyTo(it) } }
    }
}

tasks.register<JavaExec>("runBungeeCord") {
    group = "e2e"
    description = "Runs BungeeCord in front of runServer_1_8_8 and runServer_1_8_8_plain."
    dependsOn(downloadBungeeCord)
    classpath(bungeeCordJar)
    javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(21) }
    standardInput = System.`in`
    val dir = layout.projectDirectory.dir("run/bungeecord").asFile
    workingDir = dir

    doFirst {
        dir.mkdirs()
        val config = dir.resolve("config.yml")
        if (!config.exists()) {
            config.writeText(
                """
                online_mode: false
                ip_forward: false
                listeners:
                - host: 0.0.0.0:25577
                  motd: e2e BungeeCord
                  priorities:
                  - protocol
                  force_default_server: true
                  forced_hosts: {}
                servers:
                  protocol:
                    address: 127.0.0.1:25565
                    motd: protocol
                    restricted: false
                  plain:
                    address: 127.0.0.1:25567
                    motd: plain
                    restricted: false
                """.trimIndent() + "\n"
            )
        }
    }
}
