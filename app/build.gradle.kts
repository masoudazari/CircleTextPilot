plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ir.postbot.circletextpilot"
    compileSdk = 36
    defaultConfig {
        applicationId = "ir.postbot.circletextpilot"
        minSdk = 29
        targetSdk = 35
        versionCode = 2
        versionName = "0.2-aks-ocr"
    }
}

dependencies {
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")
    implementation(project(":OCR-translation"))
}
