import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.devtools.ksp)
    alias(libs.plugins.androidx.navigation.safeargs.kotlin)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.google.firebase.crashlytics)
    alias(libs.plugins.google.gms.google.services)
}

android {
    namespace = "com.example.base"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.habittracker.todolist.daily"
        minSdk = 24
        targetSdk = 37
        versionCode = 100
        versionName = "1.0.0"

        testApplicationId = "com.example.base.test"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        base.archivesName = "habit-tracker_v${versionName}"
    }

    flavorDimensions += "adsEngine"
    productFlavors {
        create("legacy") { dimension = "adsEngine" }
        create("nextgen") {
            dimension = "adsEngine";
            isDefault = true
        }
    }

    buildTypes {
        debug {
            manifestPlaceholders += mapOf(
                "admob_app_id" to "ca-app-pub-3940256099942544~3347511713"
            )
            buildConfigField("String", "config_id_ads", "\"config_id_ads_debug\"")
            buildConfigField("String", "config_ads", "\"config_ads_debug\"")

            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }

        release {
            manifestPlaceholders += mapOf(
                "admob_app_id" to "ca-app-pub-3940256099942544~3347511713"
            )
            buildConfigField("String", "config_id_ads", "\"config_id_ads_release\"")
            buildConfigField("String", "config_ads", "\"config_ads_release\"")

            isMinifyEnabled = false
            isDebuggable = false

            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true

        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    bundle {
        // split language = false
        language {
            enableSplit = false
        }

        // split multi screen = false
        density {
            enableSplit = false
        }

        abi {
            enableSplit = true
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        freeCompilerArgs.add("-XXLanguage:+ExplicitBackingFields")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    // Lifecycle
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // Kotlin Coroutine
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    // Glide
    implementation(libs.glide)
    implementation(libs.glide.ksp)

    // Gson
    implementation(libs.gson)
    implementation(libs.jetbrains.kotlinx.serialization.json)

    // DI: koin
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.navigation)

    // Room DB
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.room.runtime)

    // Navigation
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)

    // lottie
    implementation(libs.lottie)

    // ssp, sdp
    implementation(libs.ssp.android)
    implementation(libs.sdp.android)
    // custom crash
    implementation(libs.customactivityoncrash)

    // media 3
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)

    // rating bar
    implementation(libs.simpleratingbar)

    // firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.storage)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.config)
    implementation(libs.firebase.messaging.ktx)

    // mediation
    "legacyImplementation"(libs.play.services.ads)
    "legacyImplementation"(libs.facebook.core)
    "legacyImplementation"(libs.google.ads.mediation.facebook)
    "legacyImplementation"(libs.google.ads.mediation.applovin)
    "legacyImplementation"(libs.google.ads.mediation.pangle)
    "legacyImplementation"(libs.google.ads.mediation.unity)
    "legacyImplementation"(libs.google.ads.mediation.inmobi)

    // shimmer
    implementation(libs.shimmer)
    // billing
    implementation(libs.billing.ktx)
    // adjust
    implementation(libs.adjust.sdk)
    implementation(libs.installreferrer)
    implementation(libs.play.services.ads.identifier)

    // 1. Thêm thư viện hỗ trợ Desugaring này vào đầu danh sách dependencies
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    // module
    "legacyImplementation"(project(":ads"))
    // SDK-neutral API + AdMob, MAX, InMobi, LevelPlay, Liftoff, Meta and Unity providers.
    "nextgenImplementation"(project(":ads-switch"))
    implementation(project(":ads-network-core"))
    implementation(libs.google.ump)
}
