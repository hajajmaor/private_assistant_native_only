plugins {
    id("com.android.application")
    id("kotlin-android")
    // The Flutter Gradle Plugin must be applied after the Android and Kotlin Gradle plugins.
    id("dev.flutter.flutter-gradle-plugin")
}

android {
    namespace = "com.hajajprojects.private_assistant_native_only"
    compileSdk = flutter.compileSdkVersion
    ndkVersion = flutter.ndkVersion

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = JavaVersion.VERSION_17.toString()
    }

    defaultConfig {
        // TODO: Specify your own unique Application ID (https://developer.android.com/studio/build/application-id.html).
        applicationId = "com.hajajprojects.private_assistant_native_only"
        // You can update the following values to match your application needs.
        // For more information, see: https://flutter.dev/to/review-gradle-config.
        // MediaPipe LLM requires a higher minSdk; set to 24 per integration requirements.
        minSdk = 24
        targetSdk = flutter.targetSdkVersion
        versionCode = flutter.versionCode
        versionName = flutter.versionName
    }

    buildTypes {
        release {
            // TODO: Add your own signing config for the release build.
            // Signing with the debug keys for now, so `flutter run --release` works.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
}

flutter {
    source = "../.."
}

// Add native dependencies below. Replace the MediaPipe artifact with the
// latest official artifact and version from the MediaPipe docs.
dependencies {
    // Coroutines for async work on Android side
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    // MediaPipe LLM Inference task (Google AI Edge / MediaPipe GenAI)
    implementation("com.google.mediapipe:tasks-genai:0.10.29")
    // MediaPipe vision and audio task libraries (provide MPImage helpers and audio support)
    implementation("com.google.mediapipe:tasks-vision:0.20230731")
    implementation("com.google.mediapipe:tasks-audio:0.20230731")
}
