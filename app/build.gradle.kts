import java.util.Properties
import java.io.FileInputStream

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
    alias(libs.plugins.firebase.perf)
}

val localProperties = Properties().apply {
    val localPropsFile = rootProject.file("local.properties")
    if (localPropsFile.exists()) {
        FileInputStream(localPropsFile).use { load(it) }
    }
}
val openRouterApiKey: String = localProperties.getProperty("OPENROUTER_API_KEY", "")
val releaseStorePassword: String = localProperties.getProperty("ZENVORA_KEYSTORE_PASSWORD")
    ?: System.getenv("ZENVORA_KEYSTORE_PASSWORD")
    ?: ""
val releaseKeyAlias: String = localProperties.getProperty("ZENVORA_KEY_ALIAS")
    ?: System.getenv("ZENVORA_KEY_ALIAS")
    ?: "zenvora-upload-key"
val releaseKeyPassword: String = localProperties.getProperty("ZENVORA_KEY_PASSWORD")
    ?: System.getenv("ZENVORA_KEY_PASSWORD")
    ?: ""

android {
    namespace = "com.zenvora.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.xpeartz.zenvora"
        minSdk = 26
        targetSdk = 36
        versionCode = 12
        versionName = "1.0.12"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        buildConfigField("String", "OPENROUTER_API_KEY", "\"$openRouterApiKey\"")
        buildConfigField("String", "OPENROUTER_MODEL", "\"google/gemini-2.0-flash-001\"")
        buildConfigField("String", "OPENROUTER_FALLBACK_MODEL", "\"meta-llama/llama-3.3-70b-instruct\"")

        ksp {
            arg("room.schemaLocation", "$projectDir/schemas")
        }
    }

    signingConfigs {
        create("release") {
            val keystoreFile = file("${rootDir}/keystore/zenvora-release-key.jks")
            if (keystoreFile.exists() && releaseStorePassword.isNotBlank() && releaseKeyPassword.isNotBlank()) {
                storeFile = keystoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            val releaseSigning = signingConfigs.getByName("release")
            if (releaseSigning.storeFile != null) {
                signingConfig = releaseSigning
            }
        }
        debug {
            isDebuggable = true
            val releaseSigning = signingConfigs.getByName("release")
            if (releaseSigning.storeFile != null) {
                signingConfig = releaseSigning
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    kotlinOptions {
        jvmTarget = "21"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.all {
            it.jvmArgs("-Dfile.encoding=UTF-8", "-Dsun.jnu.encoding=UTF-8")
        }
    }
}

dependencies {
    // AndroidX & Lifecycle
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    // Jetpack Compose BOM
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    // Dagger Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    // Room SQLite
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Coil 3.x
    implementation(libs.coil.compose)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)

    // PDFBox Android (Offline local PDF operations)
    implementation(libs.pdfbox.android)

    // ML Kit On-Device Text Recognition (100% Offline OCR - Latin + Devanagari)
    implementation(libs.mlkit.text.recognition)
    implementation(libs.mlkit.text.recognition.devanagari)

    // AndroidX Biometric (Hardware biometric prompt & app lock)
    implementation(libs.androidx.biometric)

    // AndroidX Browser (Custom Tabs for verified legal and website links)
    implementation(libs.androidx.browser)

    // Haze (Real-time GPU Frosted Glassmorphism Blur)
    implementation(libs.haze)
    implementation(libs.haze.materials)

    // CameraX (Smart In-App Document & Object Scanner)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)

    // Firebase (Authentication, Firestore, Crashlytics, Analytics breadcrumbs, Performance Monitoring)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.perf)
    implementation(libs.firebase.config)
    implementation(libs.firebase.messaging)

    // Google Play Services Auth
    implementation(libs.play.services.auth)

    // Google Mobile Ads (AdMob)
    implementation(libs.play.services.ads)

    // Google Play In-App Review & In-App Update
    implementation("com.google.android.play:app-update-ktx:2.1.0")
    implementation("com.google.android.play:review-ktx:2.0.2")
    implementation("com.android.installreferrer:installreferrer:2.2")

    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.org.json)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
