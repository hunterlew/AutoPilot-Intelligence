plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.autopilot.intelligence"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.autopilot.intelligence"
        minSdk = 26
        targetSdk = 35
        versionCode = (project.findProperty("buildNumber") as String?)?.toIntOrNull() ?: 13
        versionName = (project.findProperty("appVersion") as String?) ?: "1.9.1"
    }
    signingConfigs {
        create("stableDebug") {
            storeFile = file("$rootDir/signing/debug.keystore")
            storePassword = "ZhiJiaDebug2026!"
            keyAlias = "zhijia-debug"
            keyPassword = "ZhiJiaDebug2026!"
        }
    }
    buildTypes { getByName("debug") { signingConfig = signingConfigs.getByName("stableDebug") } }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    testImplementation("junit:junit:4.13.2")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material3:material3-icons-extended:1.2.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    debugImplementation("androidx.compose.ui:ui-tooling")
}