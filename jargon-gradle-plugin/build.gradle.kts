plugins {
    `kotlin-dsl`
}

group = "io.github.sebastienrussell"
version = libs.versions.jargon.get()

// The Kotlin Gradle plugin is provided by the consumer build, but the TestKit fixtures need it
// on the injected classpath to apply `kotlin("multiplatform")` next to the plugin under test.
val fixturePluginClasspath = configurations.create("fixturePluginClasspath")

dependencies {
    compileOnly(libs.kotlin.gradle.plugin)
    fixturePluginClasspath.name(libs.kotlin.gradle.plugin)

    testImplementation(gradleTestKit())
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.assertk)
    testRuntimeOnly(libs.junit.platform.launcher)
}

gradlePlugin {
    plugins {
        create("jargon") {
            id = "io.github.sebastienrussell.jargon"
            implementationClass = "io.github.sebastienrussell.jargon.gradle.JargonPlugin"
        }
    }
}

tasks.pluginUnderTestMetadata {
    pluginClasspath.from(fixturePluginClasspath)
}

// The plugin adds `jargon-runtime` in its own version, so fixtures resolve it from a local
// repository where the runtime build publishes its `jvm` variant.
val runtimeBuild = gradle.includedBuild("jargon-runtime")
val runtimeRepository = runtimeBuild.projectDir.resolve("build/fixture-repository")

tasks.processResources {
    val pluginVersion = version.toString()
    inputs.property("version", pluginVersion)
    filesMatching("jargon-plugin.properties") {
        expand("version" to pluginVersion)
    }
}

tasks.test {
    useJUnitPlatform()
    dependsOn(runtimeBuild.task(":publishKotlinMultiplatformPublicationToFixtureRepository"))
    dependsOn(runtimeBuild.task(":publishJvmPublicationToFixtureRepository"))
    systemProperty("jargon.runtimeRepository", runtimeRepository.absolutePath)
    inputs.dir(runtimeRepository).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("runtimeRepository")
    maxHeapSize = "1g"
}
