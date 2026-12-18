plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.doradsoft.ulpan"
    compileSdk = 36
    buildToolsVersion = "36.1.0"

    defaultConfig {
        applicationId = "com.doradsoft.ulpan"
        minSdk = 26
        targetSdk = 36
        versionCode = providers.gradleProperty("playVersionCode").map { it.toInt() }.getOrElse(5)
        versionName = "0.6.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures { compose = true }
    // Package the same privacy policy served by GitHub Pages for offline reading.
    sourceSets.getByName("main").assets.srcDir("../../docs")
    androidResources { noCompress += "onnx" }
    // Keep sideloads small, too. Play selects the device ABI from the app bundle.
    packaging { jniLibs.useLegacyPackaging = true }
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
            isUniversalApk = true
        }
    }
}

dependencies {
    val compose = platform("androidx.compose:compose-bom:2026.05.01")
    implementation(compose)
    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.23.2")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(compose)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
