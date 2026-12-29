plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ir.postbot.circletextpilot"
    compileSdk = 35
    defaultConfig {
        applicationId = "ir.postbot.circletextpilot"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1-test"
    }
}

dependencies {
    implementation("androidx.activity:activity-ktx:1.9.3")
}
