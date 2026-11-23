plugins {
    id("gg.essential.loom") version "1.15.52"
    // Forge 1.8.9 ships pack200-compressed libraries, and pack200 was removed from the JDK in Java 14.
    id("dev.architectury.architectury-pack200") version "0.1.3"
}

loom {
    forge {
        pack200Provider.set(dev.architectury.pack200.java.Pack200Adapter())
    }
    runConfigs {
        remove(getByName("server"))
    }
}

repositories {
    // Only the library under test comes from Maven Local.
    mavenLocal {
        content { includeGroup("org.mcpk.protocol") }
    }
    mavenCentral()
}

sourceSets.main {
    // FML only reads mcmod.info next to the mod's classes, so in dev the resources must share the classes directory.
    output.setResourcesDir(java.classesDirectory)
    // The scenario every e2e server sends and every e2e mod checks.
    java.srcDir("../shared/src/main/java")
}

val library = "org.mcpk.protocol:client-forge:${property("protocolVersion")}"

// The published library jar as-is, for the mods/ folder of a real installation.
val libraryJar = configurations.create("libraryJar") {
    isTransitive = false
}

dependencies {
    minecraft("com.mojang:minecraft:${property("minecraft_version")}")
    mappings(property("mcp_mappings") as String)
    forge("net.minecraftforge:forge:${property("forge_version")}")

    // As documented in docs/forge.md. The published metadata lists no client-common, so core and
    // client-common come only from the jar itself, as they do in a real installation.
    modImplementation(library)
    libraryJar(library)
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(8)
}

// Copies the production jars of the library and the e2e mods into build/e2e-mods/,
// ready for the mods/ folder of a real Forge 1.8.9 installation.
tasks.register<Sync>("collectMods") {
    group = "e2e"
    description = "Collects the production library and e2e mod jars for a real Forge 1.8.9 client."
    from(tasks.named("remapJar"))
    from(libraryJar)
    into(layout.buildDirectory.dir("e2e-mods"))
}
