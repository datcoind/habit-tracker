import java.net.URI

pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
        maven { url = URI.create("https://artifact.bytedance.com/repository/pangle") }
        maven { url = URI.create("https://android-sdk.is.com/") }
        maven {
            url = URI.create("https://dl-maven-android.mintegral.com/repository/mbridge_android_sdk_oversea")
        }
    }
}

rootProject.name = "Habit Tracker"
include(":app")
include(":ads")

include(":ads-nextgen")

// Direct network adapters and the SDK-neutral switch API.
include(":ads-network-core")
include(":ads-applovin")
include(":ads-inmobi")
include(":ads-ironsource")
include(":ads-liftoff")
include(":ads-meta")
include(":ads-unity")
include(":ads-switch")
