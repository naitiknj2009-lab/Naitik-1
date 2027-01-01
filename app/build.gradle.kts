plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.nj.kingdomai"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.nj.kingdomai"
        minSdk = 29
        targetSdk = 35
        versionCode = 10
        versionName = "0.7.0"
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
    // Bundled on-device Latin text model: OCR remains available offline after install.
    implementation("com.google.mlkit:text-recognition:16.0.1")
}
