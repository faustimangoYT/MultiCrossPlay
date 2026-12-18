// MultiCrossPlay++ — Java ↔ Bedrock crossplay for singleplayer worlds and Geyser servers.
// Copyright (C) 2026 faustimangoYT. Licensed under the GNU General Public License v3.0 (see LICENSE).
plugins {
    id("net.fabricmc.fabric-loom") version "1.20.2"
}

val modVersion: String = providers.gradleProperty("mod_version").get()
val minecraftVersion: String = providers.gradleProperty("minecraft_version").get()
val minecraftRange: String = providers.gradleProperty("minecraft_range").get()
val loaderVersion: String = providers.gradleProperty("loader_version").get()
val fabricApiVersion: String = providers.gradleProperty("fabric_api_version").get()
val modMenuVersion: String = providers.gradleProperty("modmenu_version").get()

version = "$modVersion+mc$minecraftVersion"
group = providers.gradleProperty("maven_group").get()
base.archivesName.set("MultiCrossPlay")

repositories {
    // Patched Geyser + Floodgate, installed by scripts/install-local-deps.sh
    maven(uri(layout.projectDirectory.dir("libs/maven"))) {
        name = "MultiCrossPlayLocal"
        content { includeGroup("io.github.faustimangoyt.multicrossplay.deps") }
    }
    maven("https://maven.terraformersmc.com/releases") {
        name = "TerraformersMC"
        content { includeGroup("com.terraformersmc") }
    }
    maven("https://repo.opencollab.dev/maven-snapshots/")
    mavenCentral()
}

// Geyser (patched for Java 26.4 + 26.4.1, see patches/) and Floodgate are built by scripts/build-deps.sh
val geyserJar = file("libs/Geyser-Fabric.jar")
val floodgateJar = file("libs/floodgate-fabric.jar")

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    implementation("net.fabricmc:fabric-loader:$loaderVersion")
    implementation("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")

    // Optional: config screen inside Mod Menu
    compileOnly("com.terraformersmc:modmenu:$modMenuVersion") { isTransitive = false }

    // Bundled mods (jar-in-jar)
    compileOnly(files(geyserJar))
    // Geyser API types that live in Geyser's nested jars (compile only; Geyser provides them at runtime)
    compileOnly(zipTree(geyserJar).matching { include("META-INF/jars/base-api-*.jar", "META-INF/jars/events-*.jar", "META-INF/jars/api-*.jar", "META-INF/jars/cumulus-*.jar") })
    compileOnly(files(floodgateJar))
    include("io.github.faustimangoyt.multicrossplay.deps:geyser-fabric:2.12.2-mcp.1")
    include("io.github.faustimangoyt.multicrossplay.deps:floodgate-fabric:2.2.8-mcp.1")
    // Development runs and client tests load the bundled mods directly
    localRuntime("io.github.faustimangoyt.multicrossplay.deps:geyser-fabric:2.12.2-mcp.1")
    localRuntime("io.github.faustimangoyt.multicrossplay.deps:floodgate-fabric:2.2.8-mcp.1")

    // Xbox Live broadcaster (MCXboxBroadcast core, minimal mode), shaded + relocated
    implementation(project(path = ":xbox-core", configuration = "shadow"))
    include(project(path = ":xbox-core", configuration = "shadow"))

    // Windows DPAPI for the encrypted Xbox token (JNA ships with Minecraft)
    compileOnly("net.java.dev.jna:jna:5.17.0")
    compileOnly("net.java.dev.jna:jna-platform:5.17.0")

    testImplementation("org.junit.jupiter:junit-jupiter:5.13.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(25)
    options.compilerArgs.addAll(listOf("-Xlint:deprecation", "-Xlint:unchecked"))
}

tasks.processResources {
    val props = mapOf(
        "version" to project.version.toString(),
        "minecraft_range" to minecraftRange,
        "loader_version" to loaderVersion
    )
    inputs.properties(props)
    filesMatching("fabric.mod.json") { expand(props) }
}

tasks.jar {
    from("LICENSE") { rename { "LICENSE_MultiCrossPlay" } }
    from("CREDITS.md")
    from("NOTICE.md")
    from("licenses") { into("META-INF/licenses") }
}

tasks.test {
    useJUnitPlatform()
}

loom {
    runs {
        named("client") { ideConfigGenerated(true) }
        named("server") { ideConfigGenerated(true) }
    }
}

// Automated client tests (real game, real world): ./gradlew runClientGameTest (headless with xvfb-run on Linux)
fabricApi {
    configureTests {
        createSourceSet = true
        modId = "multicrossplay-gametest"
        enableGameTests = false
        enableClientGameTests = true
        eula = true
    }
}
