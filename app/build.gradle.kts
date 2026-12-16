plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

val appVersionCode = (project.findProperty("VERSION_CODE") as? String)?.toIntOrNull() ?: 1
val appVersionName = (project.findProperty("VERSION_NAME") as? String) ?: "1.0.0"

android {
    namespace = "com.qurani.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.qurani.app"
        minSdk = 24
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
        ndk {
            abiFilters += listOf("armeabi-v7a", "arm64-v8a", "x86_64")
        }
    }

    signingConfigs {
        val envKeystore = System.getenv("KEYSTORE_FILE")
        val resolvedKeystore = if (!envKeystore.isNullOrBlank() && file(envKeystore).exists()) {
            file(envKeystore)
        } else {
            file("qurani-release.keystore")
        }
        val resolvedStorePass = System.getenv("KEYSTORE_PASSWORD") ?: "qurani123"
        val resolvedAlias = System.getenv("KEY_ALIAS") ?: "qurani"
        val resolvedKeyPass = System.getenv("KEY_PASSWORD") ?: "qurani123"

        getByName("debug") {
            if (resolvedKeystore.exists()) {
                storeFile = resolvedKeystore
                storePassword = resolvedStorePass
                keyAlias = resolvedAlias
                keyPassword = resolvedKeyPass
            }
        }
        create("release") {
            if (resolvedKeystore.exists()) {
                storeFile = resolvedKeystore
                storePassword = resolvedStorePass
                keyAlias = resolvedAlias
                keyPassword = resolvedKeyPass
            } else {
                val debugSigning = signingConfigs.getByName("debug")
                storeFile = debugSigning.storeFile
                storePassword = debugSigning.storePassword
                keyAlias = debugSigning.keyAlias
                keyPassword = debugSigning.keyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        noCompress += listOf("onnx", "txt", "mdl", "fst", "ark", "int", "conf", "bin", "json", "raw")
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        jniLibs {
            useLegacyPackaging = true
            pickFirsts += listOf("**/libonnxruntime.so")
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.11.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")

    // Navigation & DataStore
    implementation("androidx.navigation:navigation-compose:2.8.4")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Room Local Database for Custom Texts, Bookmarks, Notes & Recitation History
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // WorkManager for local daily reminders
    implementation("androidx.work:work-runtime-ktx:2.10.0")

    // Serialization
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Offline Quran Speech Recognition (Sherpa-ONNX)
    implementation(files("libs/sherpa-onnx-2.0.4.aar"))
    // Microsoft ONNX Runtime for optional downloadable Quran ASR / Phonetic packs
    if (file("libs/onnxruntime-android-patched.aar").exists()) {
        implementation(files("libs/onnxruntime-android-patched.aar"))
    } else {
        implementation("com.microsoft.onnxruntime:onnxruntime-android:1.20.0")
    }

    // Media3 ExoPlayer for offline recitation playback with speed & loop controls
    implementation("androidx.media3:media3-exoplayer:1.5.0")
    implementation("androidx.media3:media3-session:1.5.0")

    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
