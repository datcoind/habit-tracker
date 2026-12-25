plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.ads.sdk"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 24

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }

        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

    // lifecycle
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // ssp, sdp
    implementation(libs.ssp.android)
    implementation(libs.sdp.android)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.storage)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.config)

    // mediation
    implementation(libs.play.services.ads)
    implementation(libs.facebook.core)
    implementation(libs.google.ads.mediation.facebook)
    implementation(libs.google.ads.mediation.applovin)
    implementation(libs.google.ads.mediation.pangle)
    implementation(libs.google.ads.mediation.unity)
    implementation(libs.google.ads.mediation.inmobi)
    implementation(libs.google.ads.mediation.vungle)
    implementation(libs.google.ads.mediation.mintegral)

    // Adjust
    implementation(libs.adjust.sdk)
    implementation(libs.installreferrer)
    // Add the following if you are using the Adjust SDK inside web views on your app
    implementation(libs.adjust.android.webbridge)
    implementation(libs.play.services.ads.identifier)

    // shimmer
    implementation(libs.shimmer)
}