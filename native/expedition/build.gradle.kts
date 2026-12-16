plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.ryaneid.atlascraft.expedition"
    compileSdk = 36
    buildToolsVersion = "36.0.0"
    defaultConfig { minSdk = 24 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets.getByName("main").assets.srcDir(layout.buildDirectory.dir("generated/expedition-assets"))
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    implementation("org.godotengine:godot:4.8.0.stable")
    implementation("androidx.fragment:fragment:1.8.6")
}

val game = layout.projectDirectory.dir("game")
val pack = layout.buildDirectory.file("generated/expedition-assets/expedition.pck")
val editor = providers.environmentVariable("ATLAS_GODOT_4_8")

val copyPlaces by tasks.registering(Copy::class) {
    from(rootProject.layout.projectDirectory.dir("app/src/main/assets")) {
        include("places-to-visit.json", "regional-terrain-sites.json")
    }
    into(game.dir("generated"))
}

val importExpedition by tasks.registering(Exec::class) {
    dependsOn(copyPlaces)
    description = "Import the isolated offline Godot game resources."
    inputs.files(fileTree(game.asFile) { exclude(".godot/**", "engine-screenshots/**") })
    outputs.dir(game.dir(".godot"))
    workingDir(game.asFile)
    doFirst {
        val executable = editor.orNull ?: error("Point ATLAS_GODOT_4_8 to the verified Godot 4.8 editor executable.")
        commandLine(executable, "--headless", "--path", game.asFile.absolutePath, "--editor", "--import")
    }
}

val bundleExpedition by tasks.registering(Exec::class) {
    dependsOn(importExpedition)
    inputs.files(fileTree(game.asFile) { exclude(".godot/**", "engine-screenshots/**") })
    outputs.file(pack)
    workingDir(game.asFile)
    doFirst {
        pack.get().asFile.parentFile.mkdirs()
        commandLine(editor.get(), "--headless", "--path", game.asFile.absolutePath,
            "--export-pack", "Embedded Expedition", pack.get().asFile.absolutePath)
    }
}

tasks.named("preBuild") { dependsOn(bundleExpedition) }
