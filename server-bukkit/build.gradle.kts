description = "Server-bukkit module — Bukkit/Spigot/Paper platform implementation"

repositories {
    maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
}

dependencies {
    api(project(":server-common"))
    compileOnly("org.bukkit:bukkit:1.8.8-R0.1-SNAPSHOT")
}
