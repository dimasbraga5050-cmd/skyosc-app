plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "br.com.skyosc.app"
    compileSdk = 34

    defaultConfig {
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "12.1"
    }

    // Um codigo, tres aplicativos. Cada flavor gera um APK independente.
    flavorDimensions += "produto"
    productFlavors {
        create("skyosc") {
            dimension = "produto"
            applicationId = "br.com.skyosc.app"
            resValue("string", "app_name", "SkyOSC")
            resValue("string", "skyosc_url", "https://skyosc.com/")
        }
        create("skyerp") {
            dimension = "produto"
            applicationId = "br.com.skyerp.app"
            resValue("string", "app_name", "SkyERP")
            resValue("string", "skyosc_url", "https://skyerp.com.br/")
        }
        create("skyclinica") {
            dimension = "produto"
            applicationId = "br.com.skyclinica.app"
            resValue("string", "app_name", "SkyClinica")
            resValue("string", "skyosc_url", "https://skyclinica.com/")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.core:core-ktx:1.13.1")
}
