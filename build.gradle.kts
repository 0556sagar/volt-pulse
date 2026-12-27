plugins {
    id("com.android.application") version "30.0.3" apply true
    id("org.jetbrains.kotlin.android") version "2.0.0" apply true
    id("com.android.libsu") version "1.0.0" apply true
}

android {
    compileSdk = 35
    targetSdk = 35
    minSdk = 26

    defaultConfig {
        applicationId = "io.github.voltpulse.battery"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    kotlinOptions {
        jvmTarget = "1.8"
        freeCompilerOptions {
            // Kotlin 2.0 compatibility
        }
    }

    buildFeatures {
        viewBinding = true
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.0"
    }

    dependencies {

        // Jetpack Compose Material 3
        implementation("androidx.compose.material3:material3:1.3.0-rc02")
        implementation("androidx.compose.ui:ui-tooling-preview:1.3.0-rc02")

        // Lifecycle and room
        implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.0")
        implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.0")
        implementation("androidx.room:room-ktx:2.5.2")
        kapt("androidx.room:room-compiler:2.5.2")

        // coroutines and flow
        implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.0")

        // Material icons
        implementation("androidx.compose.material:material-icons-core:1.3.0-rc02")

        // Firebase/Google services (optional)
        // implementation(platform("com.google.firebase:firebase-bom:32.6.0"))
        // implementation("com.google.firebase:firebase-analytics-ktx")

        // libsu for root access
        implementation("com.github.topjohnwu.libsu:core:10.0.0")

        // Take advantage of incremental annotation processing
        annotationProcessor("androidx.room:room-compiler:2.5.2")
    }
}