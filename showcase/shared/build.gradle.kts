import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.multiplatform.library)
    id("io.github.sebastienrussell.jargon")
}

kotlin {
    android {
        namespace = "io.github.sebastienrussell.jargon.showcase.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = 24
        compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
    }
    iosArm64()
    iosSimulatorArm64()
}

jargon {
    packageName = "io.github.sebastienrussell.jargon.showcase"
    defaultLocale = "en"
}
