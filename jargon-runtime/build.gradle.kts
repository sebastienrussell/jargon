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
        // The runtime and its tests call the API reserved for the generated code.
        all {
            languageSettings.optIn("io.github.sebastienrussell.jargon.JargonGeneratedApi")
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

publishing {
    // Coordinates and POM are ready for a public release; v1 publishes to mavenLocal only.
    publications.withType<MavenPublication>().configureEach {
        pom {
            name = "Jargon runtime"
            description = "Kotlin Multiplatform runtime of Jargon: Locale resolution and Fallback chain for the generated Accessors."
            url = "https://github.com/sebastienrussell/jargon"
            licenses {
                license {
                    name = "The Apache License, Version 2.0"
                    url = "https://www.apache.org/licenses/LICENSE-2.0.txt"
                    distribution = "repo"
                }
            }
            developers {
                developer {
                    id = "sebastienrussell"
                    name = "sebastienrussell"
                    url = "https://github.com/sebastienrussell"
                }
            }
            scm {
                url = "https://github.com/sebastienrussell/jargon"
                connection = "scm:git:https://github.com/sebastienrussell/jargon.git"
                developerConnection = "scm:git:ssh://git@github.com/sebastienrussell/jargon.git"
            }
        }
    }

    repositories {
        // Read by the plugin's TestKit fixtures.
        maven {
            name = "fixture"
            url = uri(layout.buildDirectory.dir("fixture-repository"))
        }
    }
}
