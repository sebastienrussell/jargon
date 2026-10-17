pluginManagement {
    includeBuild("jargon-gradle-plugin")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "jargon"

// The runtime is its own build so that the Showcase, like any consumer, depends on it by its
// Maven coordinates, which Gradle substitutes with the included build.
includeBuild("jargon-runtime")

include(":showcase:shared")
include(":showcase:androidApp")
