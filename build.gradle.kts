plugins {
    id("java-library")
    id("com.gradleup.shadow") version "9.4.1" apply false
}

// Releases go to Maven Central. Every module publishes into one staging directory, which is
// zipped into a single bundle and uploaded to the Central Portal as one deployment.
val stagingDir = layout.buildDirectory.dir("staging-deploy")

val cleanStaging = tasks.register<Delete>("cleanStaging") {
    description = "Deletes the staging directory, so a bundle never carries leftovers of an earlier build."
    delete(stagingDir)
}

tasks.register<Zip>("centralBundle") {
    group = "publishing"
    description = "Publishes every module into the staging directory and zips it into a Central Portal bundle."
    // Every subproject publishes, including the Loom-based client mods.
    dependsOn(subprojects.map { "${it.path}:publishAllPublicationsToStagingRepository" })
    from(stagingDir) {
        // Central builds its own metadata; the bundle only carries the artifacts.
        exclude("**/maven-metadata.xml*")
    }
    destinationDirectory = layout.buildDirectory.dir("central")
    archiveFileName = "central-bundle.zip"
}

subprojects {
    plugins.apply("java-library")

    group = "org.mcpk.protocol"
    version = rootProject.version

    repositories {
        mavenCentral()
    }

    dependencies {
        compileOnlyApi("org.jspecify:jspecify:1.0.0")
        compileOnly("org.projectlombok:lombok:1.18.46")
        annotationProcessor("org.projectlombok:lombok:1.18.46")

        // JUnit 6 requires Java 17, so the Java 8 modules stay on the 5.x line.
        testImplementation(platform("org.junit:junit-bom:5.14.1"))
        testImplementation("org.junit.jupiter:junit-jupiter")
        testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }

    tasks.withType<Jar>().configureEach {
        from(rootProject.file("LICENSE")) {
            into("META-INF")
            // Shadow and remap jars also see the copy inside the jars they repackage.
            duplicatesStrategy = DuplicatesStrategy.EXCLUDE
        }
    }

    // Default to a Java 8 toolchain to ensure compatibility with minecraft 1.8.
    // Modules needing a newer version override this in their own build file.
    java {
        toolchain {
            languageVersion = JavaLanguageVersion.of(8)
        }
    }

    // The plain-Java library modules are published as Maven artifacts so consumers can depend on them.
    if (name in listOf("core", "client-common", "server-common", "server-bukkit", "server-minestom")) {
        plugins.apply("maven-publish")

        // Sources and javadoc are required by Maven Central and useful in any IDE.
        // The client mods set up their own sources and javadoc jars next to Loom.
        java {
            withSourcesJar()
            withJavadocJar()
        }

        extensions.configure<PublishingExtension> {
            publications.create<MavenPublication>("mavenJava") {
                from(components["java"])
            }
        }
    }

    tasks.withType<Javadoc>().configureEach {
        // Doc comments use Markdown (///), which javadoc only reads from JDK 23 on. JDK 8's
        // javadoc skips them silently and produces empty jars, so always run JDK 25's javadoc
        // and pin --release to the module's own toolchain so it documents against that JDK's API.
        javadocTool = project.extensions.getByType<JavaToolchainService>().javadocToolFor {
            languageVersion = JavaLanguageVersion.of(25)
        }
        val release = project.extensions.getByType<JavaPluginExtension>().toolchain.languageVersion.get().asInt()
        (options as StandardJavadocDocletOptions).apply {
            addStringOption("-release", release.toString())
            encoding = "UTF-8"
            // Lombok generates accessors that javadoc cannot see, so references to them
            // would otherwise fail the build on missing-symbol and missing-tag errors.
            addStringOption("Xdoclint:none", "-quiet")
        }
    }

    // Applies to the client mods too, which apply maven-publish in their own build files.
    plugins.withId("maven-publish") {
        plugins.apply("signing")

        extensions.configure<PublishingExtension> {
            repositories {
                maven {
                    name = "staging"
                    url = uri(stagingDir.get().asFile)
                }
            }

            publications.withType<MavenPublication>().configureEach {
                pom {
                    name = "Parkour Protocol :: ${project.name}"
                    // Set lazily: subprojects set their description after this block runs.
                    description = provider { project.description }
                    url = "https://github.com/minecraft-parkour/parkour-protocol"

                    licenses {
                        license {
                            name = "MIT License"
                            url = "https://github.com/minecraft-parkour/parkour-protocol/blob/main/LICENSE"
                            distribution = "repo"
                        }
                    }

                    developers {
                        developer {
                            id = "minecraft-parkour"
                            name = "Parkour Protocol contributors"
                            url = "https://github.com/minecraft-parkour"
                        }
                    }

                    scm {
                        connection = "scm:git:https://github.com/minecraft-parkour/parkour-protocol.git"
                        developerConnection = "scm:git:ssh://git@github.com/minecraft-parkour/parkour-protocol.git"
                        url = "https://github.com/minecraft-parkour/parkour-protocol"
                    }

                    issueManagement {
                        system = "GitHub Issues"
                        url = "https://github.com/minecraft-parkour/parkour-protocol/issues"
                    }
                }
            }
        }

        // Maven Central requires a signature for every file. CI passes the key as the
        // signingKey and signingPassword properties; without them (e.g. publishToMavenLocal
        // on a dev machine) nothing is signed.
        val signingKey = providers.gradleProperty("signingKey").orNull
        if (signingKey != null) {
            extensions.configure<SigningExtension> {
                useInMemoryPgpKeys(signingKey, providers.gradleProperty("signingPassword").orNull)
                sign(extensions.getByType<PublishingExtension>().publications)
            }
        }

        tasks.matching { it.name.endsWith("ToStagingRepository") }.configureEach {
            dependsOn(cleanStaging)
        }
    }
}
