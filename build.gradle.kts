plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "ir.demo.trader"
    compileSdk = 35
    defaultConfig {
        applicationId = "ir.demo.trader"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "0.1-demo"
    }
}
