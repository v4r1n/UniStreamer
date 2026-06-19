plugins {
    kotlin("jvm")
    kotlin("plugin.serialization")
    id("com.gradleup.shadow")
}

kotlin {
    jvmToolchain(25)
}

dependencies {
    implementation(project(":core"))
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
    implementation("org.bstats:bstats-bukkit:3.2.1")

    compileOnly("io.papermc.paper:paper-api:26.1.2.build.65-stable")
    compileOnly("me.clip:placeholderapi:2.11.6")

    testImplementation(kotlin("test"))
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
}

tasks {
    jar { enabled = false }
    shadowJar {
        archiveBaseName.set("UniStreamer")
        archiveClassifier.set("")
        relocate("org.bstats", "com.v4r1n.unistreamer.libs.bstats")
        relocate("kotlinx.serialization", "com.v4r1n.unistreamer.libs.kotlinx.serialization")
        relocate("kotlinx.coroutines", "com.v4r1n.unistreamer.libs.kotlinx.coroutines")
    }
    build {
        dependsOn(shadowJar)
    }
}
