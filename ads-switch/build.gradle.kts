plugins { alias(libs.plugins.android.library) }
android {
    namespace = "com.ads.network.bundle"
    compileSdk { version = release(37) }
    defaultConfig {
        minSdk = 24
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
}
dependencies {
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    api(project(":ads-network-core"))
    api(project(":ads-nextgen"))
    api(project(":ads-applovin"))
    api(project(":ads-inmobi"))
    api(project(":ads-ironsource"))
    api(project(":ads-liftoff"))
    api(project(":ads-meta"))
    api(project(":ads-unity"))
}
