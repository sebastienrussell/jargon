import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `kotlin-dsl`
    `maven-publish`
}

group = "io.github.sebastienrussell"
version = libs.versions.jargon.get()

// The Kotlin Gradle plugin is provided by the consumer build, but the TestKit fixtures need it
// on the injected classpath to apply `kotlin("multiplatform")` next to the plugin under test.
val fixturePluginClasspath = configurations.create("fixturePluginClasspath")

dependencies {
    compileOnly(libs.kotlin.gradle.plugin)
    // Reads Locale tags and Translations exactly like the runtime does at execution.
    implementation("io.github.sebastienrussell:jargon-runtime:$version")
    fixturePluginClasspath.name(libs.kotlin.gradle.plugin)

    testImplementation(gradleTestKit())
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.assertk)
    testRuntimeOnly(libs.junit.platform.launcher)
}

// Java 17 is the oldest version that runs Gradle 9: without a target, the plugin would require the JDK that built it.
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        optIn.add("io.github.sebastienrussell.jargon.JargonGeneratedApi")
        jvmTarget = JvmTarget.JVM_17
        // Hides the JDK APIs added after Java 17, which the bytecode target alone would let through.
        freeCompilerArgs.add("-Xjdk-release=17")
    }
}

gradlePlugin {
    plugins {
        create("jargon") {
            id = "io.github.sebastienrussell.jargon"
            implementationClass = "io.github.sebastienrussell.jargon.gradle.JargonPlugin"
            displayName = "Jargon"
            description = "Generates typed Kotlin Multiplatform Accessors from a single JSON Translation file."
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

// The plugin is also published there, with its marker, for the fixture that applies it like an external project.
val pluginRepository = layout.buildDirectory.dir("fixture-repository")

tasks.test {
    useJUnitPlatform()
    dependsOn("publishAllPublicationsToFixtureRepository")
    systemProperty("jargon.pluginRepository", pluginRepository.get().asFile.absolutePath)
    systemProperty("jargon.version", version.toString())
    systemProperty("jargon.kotlinVersion", libs.versions.kotlin.get())
    dependsOn(runtimeBuild.task(":publishKotlinMultiplatformPublicationToFixtureRepository"))
    dependsOn(runtimeBuild.task(":publishJvmPublicationToFixtureRepository"))
    systemProperty("jargon.runtimeRepository", runtimeRepository.absolutePath)
    inputs.dir(runtimeRepository).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("runtimeRepository")
    maxHeapSize = "1g"
}

publishing {
    repositories {
        maven {
            name = "fixture"
            url = uri(pluginRepository)
        }
        // Credentials come from the Gradle properties gitHubPackagesUsername and gitHubPackagesPassword.
        maven {
            name = "gitHubPackages"
            url = uri("https://maven.pkg.github.com/sebastienrussell/jargon")
            credentials(PasswordCredentials::class)
        }
    }
    // Released on GitHub Packages by the release workflow; coordinates and POM are ready for Maven Central.
    publications.withType<MavenPublication>().configureEach {
        pom {
            name = "Jargon Gradle plugin"
            description = "Gradle plugin of Jargon: validates the JSON Translation file and generates typed Kotlin Multiplatform Accessors."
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
}
