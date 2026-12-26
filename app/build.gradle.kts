// NEXUSWAVE-ANDROID - the app. Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.
plugins { id("com.android.application"); id("org.jetbrains.kotlin.plugin.compose") }

android {
    namespace = "es.electrohobby3d.nexuswave"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    defaultConfig {
        applicationId = "es.electrohobby3d.nexuswave"
        minSdk = 26
        targetSdk = 37
        versionCode = 4
        versionName = "0.0.4"
        // The only instrumented test takes the pictures of the screens in an emulator of the CI; it is not part of any release.
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures { compose = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui")
    // The release lint refuses the old androidx.fragment that comes in transitively with the activity result API.
    implementation("androidx.fragment:fragment:1.8.9")
    // The Data Layer of Wear OS, to hand the session over to the watch.
    implementation("com.google.android.gms:play-services-wearable:20.0.1")
    // Reads the pairing QR code; it needs no camera permission of its own.
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
    testImplementation("junit:junit:4.13.2")
    // The unit tests run without Android, whose own org.json is only a stub there.
    testImplementation("org.json:json:20250517")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation(platform("androidx.compose:compose-bom:2026.12.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
