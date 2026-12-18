pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
    id("dev.kikugie.stonecutter") version "0.10.1"
    id("dev.kikugie.loom-back-compat") version "0.4.3"
}

rootProject.name = "MultiCrossPlay"

// One jar per Minecraft family. 26.x is unobfuscated (fabric-loom); 1.21.11 is obfuscated (fabric-loom-remap):
// loom-back-compat picks the right Loom for each version.
stonecutter {
    create(rootProject) {
        versions("1.21.11", "26.1.2", "26.2", "26.3", "26.4")
        vcsVersion = "26.4"
    }
}

loomx {
    loomVersion = "1.20.2"
}

include("xbox-core")
