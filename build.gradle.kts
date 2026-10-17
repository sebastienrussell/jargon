plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.multiplatform.library) apply false
}

val includedBuildNames = listOf("jargon-runtime", "jargon-gradle-plugin")

tasks.register("build") {
    group = "build"
    description = "Builds the runtime, the plugin and the Showcase."
    dependsOn(includedBuildNames.map { gradle.includedBuild(it).task(":build") })
    dependsOn(":showcase:shared:build", ":showcase:androidApp:build")
}

tasks.register("check") {
    group = "verification"
    description = "Runs the tests of the runtime and the plugin."
    dependsOn(includedBuildNames.map { gradle.includedBuild(it).task(":check") })
}
