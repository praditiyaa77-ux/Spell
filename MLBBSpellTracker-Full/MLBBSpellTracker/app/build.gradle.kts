plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.emypedia.spelltracker"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.emypedia.spelltracker"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.1.0-beta1"
    }
}
