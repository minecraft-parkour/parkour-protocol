plugins {
    id("java")
}

subprojects {
    plugins.apply("java-library")

    group = "com.pkdata"
    version = "1.0.0-SNAPSHOT"

    repositories {
        mavenCentral()
    }

    dependencies {
        implementation("org.jspecify:jspecify:1.0.0")
    }

    // Using Java 8 to keep this compatible with minecraft 1.8
    java {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}
