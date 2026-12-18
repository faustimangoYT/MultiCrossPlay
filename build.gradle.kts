// MultiCrossPlay++ — Java ↔ Bedrock crossplay for singleplayer worlds and Geyser servers.
// Copyright (C) 2026 faustimangoYT. Licensed under the GNU General Public License v3.0 (see LICENSE).
//
// Build script shared by every Minecraft version (Stonecutter applies it to each project in versions/<mc>).
// Two ways of running Geyser, chosen per version by `geyser_mode`:
//   mod      — the patched Geyser-Fabric runs inside the server (26.4, where it was written for)
//   embedded — MultiCrossPlay++ runs Geyser's Minecraft-independent core itself (scripts/make-geyser-core.py) and
//              ViaFabric bridges its Java protocol (26.4) to the version being played; Floodgate is the official build
//              for that version
plugins {
    id("dev.kikugie.loom-back-compat")
}

// Project properties: versions/<mc>/gradle.properties first, then the root gradle.properties
fun prop(name: String): String = property(name).toString()
fun propOrEmpty(name: String): String = findProperty(name)?.toString() ?: ""

val mc = stonecutter.current.version
val modVersion = prop("mod_version")
val javaVersion = prop("java_version").toInt()
val geyserMode = prop("geyser_mode")
val embedded = geyserMode == "embedded"
val geyserBundle = prop("geyser_bundle_version")
val floodgateBundle = prop("floodgate_bundle_version")
val depsGroup = "io.github.faustimangoyt.multicrossplay.deps"

version = "$modVersion+mc$mc"
group = prop("maven_group")
base.archivesName.set("MultiCrossPlay")

stonecutter {
    constants["embedded"] = embedded
}

repositories {
    // Patched Geyser builds, installed by scripts/install-local-deps.sh
    maven(rootProject.uri("libs/maven")) {
        name = "MultiCrossPlayLocal"
        content { includeGroup(depsGroup) }
    }
    maven("https://api.modrinth.com/maven") {
        name = "Modrinth"
        content { includeGroup("maven.modrinth") }
    }
    maven("https://maven.terraformersmc.com/releases") {
        name = "TerraformersMC"
        content { includeGroup("com.terraformersmc") }
    }
    maven("https://repo.opencollab.dev/maven-snapshots/")
    mavenCentral()
}

val geyserApiJars = listOf("META-INF/jars/base-api-*.jar", "META-INF/jars/events-*.jar", "META-INF/jars/api-*.jar", "META-INF/jars/cumulus-*.jar")

dependencies {
    minecraft("com.mojang:minecraft:$mc")
    loomx.applyMojangMappings()
    modImplementation("net.fabricmc:fabric-loader:${prop("loader_version")}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${prop("fabric_api_version")}")

    // Optional: config screen inside Mod Menu
    modCompileOnly("com.terraformersmc:modmenu:${prop("modmenu_version")}") { isTransitive = false }

    if (embedded) {
        val coreJar = rootProject.file("libs/geyser-core.jar")
        compileOnly(files(coreJar))
        compileOnly(zipTree(coreJar).matching { include(geyserApiJars + listOf("META-INF/jars/cloud-core-*.jar", "META-INF/jars/geantyref-*.jar")) })
        include("$depsGroup:geyser-core:$geyserBundle")
        localRuntime("$depsGroup:geyser-core:$geyserBundle")
        // Official, unmodified builds for this Minecraft version
        include("maven.modrinth:floodgate:${prop("floodgate_version")}")
        include("maven.modrinth:viafabric:${prop("viafabric_version")}")
        modLocalRuntime("maven.modrinth:floodgate:${prop("floodgate_version")}")
        modLocalRuntime("maven.modrinth:viafabric:${prop("viafabric_version")}")
        // Development runs only: Loom does not load the ViaVersion nested in ViaFabric (the release jar does)
        modLocalRuntime("maven.modrinth:viaversion:5.13.3-SNAPSHOT+1167")
    } else {
        val geyserJar = rootProject.file("libs/Geyser-Fabric.jar")
        compileOnly(files(geyserJar))
        compileOnly(zipTree(geyserJar).matching { include(geyserApiJars) })
        compileOnly(files(rootProject.file("libs/floodgate-fabric.jar")))
        include("$depsGroup:geyser-fabric:$geyserBundle")
        include("$depsGroup:floodgate-fabric:$floodgateBundle")
        localRuntime("$depsGroup:geyser-fabric:$geyserBundle")
        localRuntime("$depsGroup:floodgate-fabric:$floodgateBundle")
    }

    // Xbox Live broadcaster (MCXboxBroadcast core, minimal mode), shaded + relocated
    implementation(project(path = ":xbox-core", configuration = "shadow"))
    include(project(path = ":xbox-core", configuration = "shadow"))

    // Windows DPAPI for the encrypted Xbox token (JNA ships with Minecraft)
    compileOnly("net.java.dev.jna:jna:5.17.0")
    compileOnly("net.java.dev.jna:jna-platform:5.17.0")

    testImplementation("org.junit.jupiter:junit-jupiter:5.13.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// Each Geyser mode compiles only its own glue, and each version only the screens it has
sourceSets.main {
    java {
        if (embedded) exclude("**/geyser/mod/**") else exclude("**/geyser/embedded/**", "**/mixin/embedded/**")
        propOrEmpty("excluded_sources").split(',').map(String::trim).filter(String::isNotEmpty).forEach { exclude(it) }
    }
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(javaVersion))
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(javaVersion)
    options.compilerArgs.addAll(listOf("-Xlint:deprecation", "-Xlint:unchecked"))
}

fun jsonList(items: List<String>) = items.joinToString(", ", "[", "]") { "\"$it\"" }

tasks.processResources {
    val depends = buildMap {
        put("fabricloader", ">=${prop("loader_version")}")
        put("fabric-api", "*")
        put("minecraft", prop("minecraft_range"))
        put("java", ">=$javaVersion")
        if (embedded) {
            put("multicrossplay-geyser-core", geyserBundle)
            put("floodgate", "*")
            put("viafabric", "*")
        } else {
            put("geyser-fabric", geyserBundle)
            put("floodgate", floodgateBundle)
        }
    }
    val props = mapOf(
        "version" to project.version.toString(),
        "depends" to depends.entries.joinToString(",\n    ", "{\n    ", "\n  }") { (k, v) -> "\"$k\": \"$v\"" },
        // Another Geyser-Fabric next to the bundled core would run a second Geyser on the same ports
        "breaks" to if (embedded) "{\n    \"geyser-fabric\": \"*\"\n  }" else "{}",
        "java_version" to javaVersion.toString(),
        "client_mixins" to jsonList(prop("client_mixins").split(',').map(String::trim).filter(String::isNotEmpty)),
        "server_mixins" to jsonList(propOrEmpty("server_mixins").split(',').map(String::trim).filter(String::isNotEmpty))
    )
    inputs.properties(props)
    filesMatching(listOf("fabric.mod.json", "*.mixins.json")) { expand(props) }
}

tasks.jar {
    from(rootProject.file("LICENSE")) { rename { "LICENSE_MultiCrossPlay" } }
    from(rootProject.file("CREDITS.md"))
    from(rootProject.file("NOTICE.md"))
    from(rootProject.file("licenses")) { into("META-INF/licenses") }
}

tasks.test {
    useJUnitPlatform()
}

loom {
    runs {
        named("client") { ideConfigGenerated(true) }
        named("server") { ideConfigGenerated(true) }
        // Client tests run on small CI machines next to Gradle
        matching { it.name == "clientGameTest" }.configureEach { vmArgs("-Xmx1536M") }
    }
}

// Collects the finished jar of this version in <root>/build/libs/<mod version>/
tasks.register<Copy>("collectJar") {
    group = "build"
    description = "Builds this version's jar and copies it to build/libs/$modVersion/"
    from(loomx.modJar.flatMap { it.archiveFile })
    into(rootProject.layout.buildDirectory.dir("libs/$modVersion"))
}

// Automated client test (real game, real world, real Bedrock join): ./gradlew :<mc>:runClientGameTest
// Headless on Linux with xvfb-run; testsrv/lan-gametest.sh drives the external Bedrock client.
fabricApi {
    configureTests {
        createSourceSet = true
        modId = "multicrossplay-gametest"
        enableGameTests = false
        enableClientGameTests = true
        eula = true
    }
}
