import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val localSettings = Properties()
rootProject.file("local.properties").takeIf { it.isFile }?.inputStream()?.use {
    localSettings.load(it)
}
val mapsKey = (localSettings.getProperty("MAPS_API_KEY") ?: System.getenv("MAPS_API_KEY")).orEmpty().trim()

android {
    namespace = "com.example.sportnearby"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.sportnearby"
        minSdk = 24
        targetSdk = 37
        versionCode = 21
        versionName = "1.21"
        manifestPlaceholders["mapsKey"] = mapsKey
        resValue("bool", "maps_enabled", mapsKey.isNotEmpty().toString())

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures { resValues = true }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation("org.osmdroid:osmdroid-android:6.1.20")
    implementation("com.google.android.gms:play-services-maps:20.1.0")
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}