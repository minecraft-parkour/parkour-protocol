rootProject.name = "e2e-forge"

pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/")
        // Essential's Loom fork, the same toolchain client-forge is built with.
        maven("https://repo.essential.gg/repository/maven-public")
        maven("https://maven.architectury.dev/")
        maven("https://maven.minecraftforge.net/")
        gradlePluginPortal()
    }
}
