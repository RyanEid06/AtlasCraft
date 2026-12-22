plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.ryaneid.atlascraft.expedition"
    compileSdk = 36
    buildToolsVersion = "36.0.0"
    defaultConfig { minSdk = 24 }
    buildFeatures { buildConfig = true }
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
    testImplementation("junit:junit:4.13.2")
}

val game = layout.projectDirectory.dir("game")
val pack = layout.buildDirectory.file("generated/expedition-assets/expedition.pck")
val editor = providers.environmentVariable("ATLAS_GODOT_4_8")

val copyPlaces by tasks.registering(Copy::class) {
    from(rootProject.layout.projectDirectory.dir("app/src/main/assets")) {
        include("places-to-visit.json", "regional-terrain-sites.json", "measured-grid-fields.json")
    }
    into(game.dir("generated"))
}

val importExpedition by tasks.registering(Exec::class) {
    dependsOn(copyPlaces)
    description = "Import the isolated offline Godot game resources."
    inputs.files(fileTree(game.asFile) { exclude(".godot/**", "engine-screenshots/**", "packed-data/**") })
    outputs.dir(game.dir(".godot"))
    workingDir(game.asFile)
    doFirst {
        val executable = editor.orNull ?: error("Point ATLAS_GODOT_4_8 to the verified Godot 4.8 editor executable.")
        commandLine(executable, "--headless", "--path", game.asFile.absolutePath, "--editor", "--import")
    }
}

// Keep source GLBs and the runtime renderer intact; use the engine's lossless
// binary framing on generated field scenes before the normal export.
val fieldPacker = rootProject.layout.projectDirectory.dir("tools/field-scene-pack")
val testFieldSceneCodec by tasks.registering(Exec::class) {
    description = "Verify lossless field storage boundaries and malformed input rejection."
    inputs.files(fileTree(fieldPacker.asFile) { include("*.gd", "project.godot") })
    workingDir(fieldPacker.asFile)
    doFirst {
        commandLine(editor.get(), "--headless", "--path", fieldPacker.asFile.absolutePath,
            "--script", "res://selftest.gd")
    }
}
val compactMeasuredFields by tasks.registering(Exec::class) {
    dependsOn(importExpedition, testFieldSceneCodec)
    description = "Losslessly compact imported measured field scenes."
    inputs.files(fileTree(fieldPacker.asFile) { include("*.gd", "project.godot") })
    workingDir(fieldPacker.asFile)
    doFirst {
        commandLine(editor.get(), "--headless", "--path", fieldPacker.asFile.absolutePath,
            "--script", "res://compact.gd", "--", game.asFile.absolutePath)
    }
}

val denseGrid = game.file("regional-gebco-five-minute.bin")
val packedDenseGrid = game.file("packed-data/regional-gebco-five-minute-packed.bin")
val packRegionalGrid by tasks.registering(Exec::class) {
    dependsOn(compactMeasuredFields)
    description = "Losslessly compress the exact dense regional elevation grid."
    inputs.file(denseGrid)
    inputs.files(fileTree(fieldPacker.asFile) { include("pack-regional.gd", "project.godot") })
    outputs.file(packedDenseGrid)
    workingDir(fieldPacker.asFile)
    doFirst {
        commandLine(editor.get(), "--headless", "--path", fieldPacker.asFile.absolutePath,
            "--script", "res://pack-regional.gd", "--", denseGrid.asFile.absolutePath,
            packedDenseGrid.asFile.absolutePath)
    }
}
val bundleExpedition by tasks.registering(Exec::class) {
    dependsOn(packRegionalGrid)
    inputs.files(fileTree(fieldPacker.asFile) { include("*.gd", "project.godot") })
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
