plugins { alias(libs.plugins.android.library) }
android {
    namespace = "com.ads.nextgen.sdk"
    compileSdk { version = release(37) }
    defaultConfig { minSdk = 24; consumerProguardFiles("consumer-rules.pro") }
    testOptions { unitTests.isIncludeAndroidResources = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_11; targetCompatibility = JavaVersion.VERSION_11 }
}
dependencies {
    api(project(":ads-network-core"))
    implementation(libs.gma.nextgen)
    api(libs.google.ump)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
