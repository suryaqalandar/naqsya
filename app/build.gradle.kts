plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.suryaqalandar.naqsya"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.suryaqalandar.naqsya"
        minSdk = 28
        targetSdk = 35
        versionCode = 22
        versionName = "0.16.1"
    }
    // Kunci tanda tangan UJI yang tetap. Pengelola HP hanya bisa diperbarui oleh APK
    // bertanda tangan sama; bila berganti, HP anak harus direset. Rilis umum wajib memakai
    // kunci lain yang disimpan sebagai GitHub Secret.
    signingConfigs {
        getByName("debug") {
            storeFile = file("uji.keystore"); storePassword = "naqsya-uji"
            keyAlias = "uji"; keyPassword = "naqsya-uji"
        }
    }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    testOptions { unitTests { isIncludeAndroidResources = true
        all { t -> System.getProperty("robolectric.dependency.repo.url")?.let { t.systemProperty("robolectric.dependency.repo.url", it) }
            t.systemProperty("roborazzi.test.record", "true"); t.maxHeapSize = "2g" } } }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2025.05.01")
    implementation(bom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.core:core-ktx:1.16.0")
    testImplementation(bom)
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.43.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.43.1")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
