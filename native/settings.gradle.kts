pluginManagement {
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "com.android.library") {
                useModule("com.android.tools.build:gradle:${requested.version}")
            }
            if (requested.id.id == "com.google.devtools.ksp") {
                // Use the pinned implementation directly, without a separate portal marker lookup.
                useModule("com.google.devtools.ksp:symbol-processing-gradle-plugin:${requested.version}")
            }
        }
    }
    repositories {
        google { content { excludeGroup("com.google.devtools.ksp") } }
        maven("https://maven-central.storage-download.googleapis.com/maven2") {
            name = "GoogleHostedMavenCentral"
            // Use the same published Central artifacts, without relying on the
            // public Central CDN rate limit during a cold GitHub runner build.
            if (System.getenv("CI") != "true") content { includeGroup("com.google.devtools.ksp") }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        providers.environmentVariable("ATLAS_GODOT_LOCAL_MAVEN").orNull?.let { runtimeMirror ->
            exclusiveContent {
                forRepository { maven { url = uri(runtimeMirror) } }
                filter { includeModule("org.godotengine", "godot") }
            }
        }
        google { content { excludeGroup("com.google.devtools.ksp") } }
        maven("https://maven-central.storage-download.googleapis.com/maven2") {
            name = "GoogleHostedMavenCentral"
            // Use the same published Central artifacts, without relying on the
            // public Central CDN rate limit during a cold GitHub runner build.
            if (System.getenv("CI") != "true") content { includeGroup("com.google.devtools.ksp") }
        }
        mavenCentral()
    }
}

rootProject.name = "AtlasCraftNative"
include(":app")
if (providers.gradleProperty("atlasExpedition").orNull == "true") include(":expedition")
