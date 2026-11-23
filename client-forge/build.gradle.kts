import net.fabricmc.loom.task.RemapJarTask

description = "Forge 1.8.9 client mod exposing the protocol to other mods"

plugins {
    // Essential's fork of Architectury Loom, the maintained toolchain for legacy Forge on modern Gradle.
    id("gg.essential.loom") version "1.15.52"
    // Forge 1.8.9 ships pack200-compressed libraries, and pack200 was removed from the JDK in Java 14.
    id("dev.architectury.architectury-pack200") version "0.1.3"
    id("com.gradleup.shadow")
    id("maven-publish")
}

base {
    archivesName = property("archives_base_name") as String
}

loom {
    forge {
        pack200Provider.set(dev.architectury.pack200.java.Pack200Adapter())
    }
    runConfigs {
        remove(getByName("server"))
    }
}

// FML only reads mcmod.info next to the mod's classes, so in dev the resources must share the classes directory.
sourceSets.main {
    output.setResourcesDir(java.classesDirectory)
}

// Forge 1.8.9 has no jar-in-jar, so the plain-Java protocol modules are shaded into the mod jar
// to make it work standalone in mods/. Package names are kept: consuming mods share these classes.
val shadowImpl: Configuration by configurations.creating

dependencies {
    minecraft("com.mojang:minecraft:${property("minecraft_version")}")
    mappings(property("mcp_mappings") as String)
    forge("net.minecraftforge:forge:${property("forge_version")}")

    // Compile-only, so the published metadata does not list client-common: its classes and core's
    // are shaded into the mod jar, and consumers compile against that jar. localRuntime is never published.
    compileOnly(project(":client-common"))
    "localRuntime"(project(":client-common"))
    shadowImpl(project(":client-common"))
}

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("mcmod.info") {
        expand("version" to project.version)
    }
}

tasks.shadowJar {
    // The dev jar still uses named mappings; remapJar below turns it into the distributable jar.
    destinationDirectory = layout.buildDirectory.dir("devlibs")
    archiveClassifier.set("all-dev")
    configurations = listOf(shadowImpl)
}

tasks.named<RemapJarTask>("remapJar") {
    inputFile.set(tasks.shadowJar.flatMap { it.archiveFile })
}

java {
    withSourcesJar()
    // Required by Maven Central.
    withJavadocJar()
}

// The shadow plugin adds the dev jar to the java component. It still uses named mappings and
// only feeds remapJar, so it must not be published. Shadow registers the variant late, hence afterEvaluate.
afterEvaluate {
    (components["java"] as AdhocComponentWithVariants)
        .withVariantsFromConfiguration(configurations["shadowRuntimeElements"]) { skip() }
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }
}
