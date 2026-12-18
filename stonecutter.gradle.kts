// MultiCrossPlay++ — Stonecutter controller: which Minecraft version the shared sources in src/ are set to.
// Switch with ./gradlew "Set active project to 1.21.11" (or any other version); build every version with ./gradlew chiseledBuild.
plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "26.4"

// Build every version and collect the jars in build/libs/<mod version>/
tasks.register("chiseledBuild") {
    group = "build"
    description = "Builds the mod for every supported Minecraft version"
    dependsOn(stonecutter.tasks.named("collectJar"))
}
