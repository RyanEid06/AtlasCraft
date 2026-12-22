import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.ryaneid.atlascraft.nativev2"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        if (findProject(":expedition") != null) {
            val abi = providers.gradleProperty("atlasExpeditionAbi").getOrElse("arm64-v8a")
            require(abi in setOf("arm64-v8a", "x86_64")) { "AtlasCraft expedition ABI must be arm64-v8a or x86_64." }
            ndk.abiFilters += abi
        }
        applicationId = "com.ryaneid.atlascraft.nativev2"
        minSdk = 24
        targetSdk = 36
        versionCode = 9
        versionName = "2.4.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures { compose = true }
    if (findProject(":expedition") != null) {
        androidResources.noCompress += "pck"
        packaging.jniLibs.useLegacyPackaging = true
    }
    sourceSets.getByName("androidTest").assets.srcDir("schemas")

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { compilerOptions { jvmTarget = JvmTarget.JVM_17 } }

ksp { arg("room.schemaLocation", project.file("schemas").path) }

dependencies {
    if (findProject(":expedition") != null) implementation(project(":expedition"))
    implementation(platform("androidx.compose:compose-bom:2025.11.01"))
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.navigation:navigation-compose:2.9.6")
    implementation("androidx.room:room-runtime:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")
    implementation("androidx.datastore:datastore-preferences:1.1.7")
    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("androidx.work:work-runtime:2.10.5")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
}
