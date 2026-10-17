plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.sebastienrussell.jargon.showcase"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    defaultConfig {
        applicationId = "io.github.sebastienrussell.jargon.showcase"
        minSdk = 24
        targetSdk = libs.versions.android.compileSdk.get().toInt()
        versionCode = 1
        versionName = libs.versions.jargon.get()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":showcase:shared"))
    implementation(libs.android.activity.compose)
    implementation(libs.android.lifecycle.viewmodel.compose)
    implementation(libs.android.lifecycle.runtime.compose)
    implementation(platform(libs.android.compose.bom))
    implementation(libs.android.compose.foundation)
    implementation(libs.android.compose.material3)
    implementation(libs.android.compose.ui)
    implementation(libs.android.compose.ui.tooling.preview)
    debugImplementation(libs.android.compose.ui.tooling)
}
