plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.voiceshield.mobile"

    // Compose 1.12 requires API 37 at compile time.
    // Runtime behavior still targets Android 16.
    compileSdk = 37

    defaultConfig {
        applicationId = "com.voiceshield.mobile"

        minSdk = 29
        targetSdk = 36

        versionCode = 2
        versionName = "0.2.0-week7"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        vectorDrawables.useSupportLibrary = true
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }

        release {
            isMinifyEnabled = true
            isShrinkResources = true

            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {

    implementation(files("libs/sherpa-onnx-1.13.8.aar"))

    implementation("com.google.ai.edge.litertlm:litertlm-android:0.17.0")

    val composeBom = platform(
        "androidx.compose:compose-bom:2026.08.00"
    )

    implementation(composeBom)
    androidTestImplementation(composeBom)

    // Android + Compose
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")

    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")

    // Coroutines
    implementation(
        "org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2"
    )

    // -------------------------------------------------
    // VoiceShield on-device Whisper
    // -------------------------------------------------

    implementation(
        "dev.ffmpegkit-maintained:whisper-android:1.0.0"
    )

    // -------------------------------------------------
    // Debug tools
    // -------------------------------------------------

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // -------------------------------------------------
    // Tests
    // -------------------------------------------------

    testImplementation("junit:junit:4.13.2")

    androidTestImplementation(
        "androidx.compose.ui:ui-test-junit4"
    )

    androidTestImplementation(
        "androidx.test.ext:junit:1.3.0"
    )
}