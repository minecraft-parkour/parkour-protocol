rootProject.name = "parkour-protocol"

pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/")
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

    "demo-server",
    "demo-client"
)
