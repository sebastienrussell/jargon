import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.multiplatform.library)
    `maven-publish`
}

group = "io.github.sebastienrussell"
version = libs.versions.jargon.get()

kotlin {
    explicitApi()

    android {
        namespace = "io.github.sebastienrussell.jargon"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions.jvmTarget.set(JvmTarget.JVM_11)
    }
    jvm {
        compilerOptions.jvmTarget.set(JvmTarget.JVM_11)
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

publishing {
    repositories {
        // Read by the plugin's TestKit fixtures.
        maven {
            name = "fixture"
            url = uri(layout.buildDirectory.dir("fixture-repository"))
        }
    }
}
