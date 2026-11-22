plugins {
    id("java-library")
    id("com.gradleup.shadow") version "9.4.1" apply false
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
        // client-fabric adds its own sources jar via Loom and publishes no javadoc.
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
        (options as StandardJavadocDocletOptions).apply {
            encoding = "UTF-8"
            // Lombok generates accessors that javadoc cannot see, so references to them
            // would otherwise fail the build on missing-symbol and missing-tag errors.
            addStringOption("Xdoclint:none", "-quiet")
        }
    }

    // Applies to client-fabric too, which applies maven-publish in its own build file.
    plugins.withId("maven-publish") {
        extensions.configure<PublishingExtension> {
            repositories {
                maven {
                    name = "pages"
                    // Every module publishes into one directory tree at the root of the build.
                    // CI pushes that tree to the gh-pages branch, which GitHub Pages then
                    // serves as a plain Maven repository.
                    url = uri(rootProject.layout.buildDirectory.dir("maven-repo").get().asFile)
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
    }
}
