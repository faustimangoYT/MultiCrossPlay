// xbox-core: the Xbox Live broadcaster used by MultiCrossPlay++.
// Based on MCXboxBroadcast (https://github.com/MCXboxBroadcast/Broadcaster, GPL-3.0) by rtm516 and contributors,
// modified for a minimal-footprint "main account" mode. Every third-party Java library it needs is shaded and
// relocated under io.github.faustimangoyt.multicrossplay.shaded so it can never clash with Geyser's own copies.
plugins {
    `java-library`
    id("com.gradleup.shadow") version "9.4.1"
}

version = "1.0.0"

val relocationBase = "io.github.faustimangoyt.multicrossplay.shaded"

repositories {
    maven("https://repo.opencollab.dev/maven-snapshots/")
    maven("https://repo.opencollab.dev/maven-releases/")
    maven("https://maven.lenni0451.net/releases")
    maven("https://maven.lenni0451.net/snapshots")
    maven("https://jitpack.io") { content { includeGroupByRegex("com\\.github\\..*") } }
    mavenCentral()
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    withSourcesJar()
}

// Provided at runtime by Minecraft itself or by the Geyser jar bundled next to us
val provided: Configuration by configurations.creating

dependencies {
    // Provided by Minecraft 26.4
    compileOnly("com.google.code.gson:gson:2.14.0")
    compileOnly("io.netty:netty-buffer:4.2.19.Final")
    compileOnly("io.netty:netty-common:4.2.19.Final")
    compileOnly("io.netty:netty-transport:4.2.19.Final")
    compileOnly("io.netty:netty-codec-http:4.2.19.Final")
    compileOnly("io.netty:netty-handler:4.2.19.Final")

    // Annotations only (not needed at runtime)
    compileOnly("org.spongepowered:configurate-extra-interface:4.2.0-GeyserMC-20251111.004649-11")
    compileOnly("org.spongepowered:configurate-core:4.2.0-GeyserMC-20251111.004649-12")

    // Shaded + relocated
    implementation("org.java-websocket:Java-WebSocket:1.5.3") { isTransitive = false }
    implementation("com.github.mizosoft.methanol:methanol:1.7.0") { isTransitive = false }
    implementation("net.raphimc:MinecraftAuth:5.0.2") {
        exclude(group = "com.google.code.gson")
        exclude(group = "org.slf4j")
    }
    implementation("org.cloudburstmc.protocol:bedrock-codec:3.0.0.Beta15-20261129.211426-8") {
        exclude(group = "io.netty")
        exclude(group = "org.cloudburstmc.fastutil.maps")
        exclude(group = "org.cloudburstmc.fastutil.sets")
        exclude(group = "org.cloudburstmc.fastutil.commons")
        exclude(group = "com.nukkitx")
    }
    implementation("org.cloudburstmc.netty:netty-transport-nethernet:2.0.0.CR6-20261203.181844-28") {
        exclude(group = "io.netty")
        exclude(group = "org.bouncycastle")
        exclude(group = "org.slf4j")
        // JNI library: must keep its original package, so we use the copy Geyser already ships
        exclude(group = "dev.opencollab", module = "libdatachannel-java")
        exclude(group = "dev.opencollab", module = "libdatachannel-java-arch-detect")
    }
    compileOnly("dev.opencollab:libdatachannel-java:0.24.6.0-20261201.112142-16")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    // Java 21: the same jar runs on Minecraft 1.21.11 (Java 21) and 26.x (Java 25)
    options.release.set(21)
    options.compilerArgs.addAll(listOf("-Xlint:-options", "-proc:none"))
}

tasks.shadowJar {
    archiveClassifier.set("")
    archiveBaseName.set("multicrossplay-xbox-core")
    mergeServiceFiles()
    // Never ship libraries Minecraft already has
    dependencies {
        exclude(dependency("io.netty:.*"))
        exclude(dependency("com.google.code.gson:.*"))
        exclude(dependency("org.slf4j:.*"))
        exclude(dependency("com.google.errorprone:.*"))
        exclude(dependency("org.jspecify:.*"))
        exclude(dependency("org.checkerframework:.*"))
        exclude(dependency("it.unimi.dsi:.*"))
        exclude(dependency("org.cloudburstmc.fastutil.*:.*"))
    }
    exclude("module-info.class", "META-INF/versions/*/module-info.class", "META-INF/maven/**", "META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
    relocate("org.java_websocket", "$relocationBase.websocket")
    relocate("com.github.mizosoft.methanol", "$relocationBase.methanol")
    relocate("net.raphimc.minecraftauth", "$relocationBase.minecraftauth")
    relocate("net.lenni0451.commons", "$relocationBase.lenni0451")
    relocate("org.cloudburstmc", "$relocationBase.cloudburstmc")
    relocate("org.jose4j", "$relocationBase.jose4j")
    relocate("net.jodah.expiringmap", "$relocationBase.expiringmap")
    relocate("com.fasterxml.jackson.annotation", "$relocationBase.jackson.annotation")
    from(rootProject.file("xbox-core/LICENSE-MCXboxBroadcast")) { into("META-INF/licenses") }
}

tasks.jar { enabled = false }
tasks.assemble { dependsOn(tasks.shadowJar) }
