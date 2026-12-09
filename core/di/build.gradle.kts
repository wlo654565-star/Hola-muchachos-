plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.kapt")
}

android {
    namespace = "com.shizuku.aioperator.core.di"
    compileSdk = 34

    defaultConfig {
        minSdk = 26
        targetSdk = 34
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    kotlinOptions {
        jvmTarget = "1.8"
        freeCompilerArgs = listOf(
            "-Xopt-in=kotlin.RequiresOptIn",
            "-Xopt-in=kotlinx.coroutines.ExperimentalCoroutinesApi"
        )
    }
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:data"))
    implementation(project(":core:shizuku"))
    implementation(project(":core:ai"))
    implementation(project(":core:security"))
    implementation(project(":core:database"))
    implementation(project(":feature:dashboard"))
    implementation(project(":feature:ai-operator"))
    implementation(project(":feature:app-analyzer"))
    implementation(project(":feature:system-monitor"))
    implementation(project(":feature:storage-analyzer"))
    implementation(project(":feature:shizuku-manager"))
    implementation(project(":feature:action-center"))
    implementation(project(":feature:command-center"))
    implementation(project(":feature:history"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:report-generator"))
    implementation(project(":feature:system-inspector"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.7.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("androidx.activity:activity-compose:1.9.0")
}
