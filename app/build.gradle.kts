plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
}

android {
    namespace = "com.noideabro.trustchain"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.noideabro.trustchain"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {

    // Android libraries
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)

    // Firebase
    implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")

    // Firebase Gemini AI
    implementation("com.google.firebase:firebase-ai")

    // Firebase App Check Debug
    implementation("com.google.firebase:firebase-appcheck-debug")

    // Java support for Firebase AI
    implementation("com.google.guava:guava:31.0.1-android")
    implementation("org.reactivestreams:reactive-streams:1.0.4")

    // PDF analysis
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")

    // Google ML Kit OCR
    implementation("com.google.mlkit:text-recognition:16.0.1")

    // Unit testing
    testImplementation(libs.junit)

    // Android testing
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}