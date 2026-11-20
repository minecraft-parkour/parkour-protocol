rootProject.name = "parkour-protocol"

pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/")
        // Essential's Loom fork, used by client-forge to build against Forge 1.8.9.
        maven("https://repo.essential.gg/repository/maven-public")
        maven("https://maven.architectury.dev/")
        maven("https://maven.minecraftforge.net/")
        gradlePluginPortal()
    }
}

include(
    "core",
    "server-common",
    "server-bukkit",
    "server-minestom",
    "client-common",
    "client-fabric",
    "client-forge"
)
