package io.github.sebastienrussell.jargon.gradle

import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import java.io.File

/**
 * A consumer KMP project with only the `jvm` target, built with the plugin under test.
 *
 * Behaviour is checked by JVM tests written inside the fixture, which call the generated
 * Accessors once compiled: the generated source itself is never inspected.
 */
class FixtureProject(private val directory: File) {

    var jargonBlock: String = """
        packageName = "com.example"
        defaultLocale = "en"
    """.trimIndent()

    var translationFilePath: String = "src/commonMain/translations.json"

    /**
     * Whether to apply the plugin like an external project does: by its id and version, resolved from a
     * Maven repository where it is published with its marker, instead of the classpath of the plugin under test.
     */
    var usePublishedPlugin: Boolean = false

    fun translations(json: String) {
        file(translationFilePath).writeText(json)
    }

    fun fixtureTest(body: String, imports: String = "") {
        file("src/jvmTest/kotlin/FixtureTest.kt").writeText(
            """
            import com.example.*
            import io.github.sebastienrussell.jargon.*
            import kotlin.test.*
            $imports

            class FixtureTest {
            $body
            }
            """.trimIndent(),
        )
    }

    /** Adds a `:consumer` module that depends on the fixture, with [source] in its `jvmMain`. */
    fun consumerModule(source: String) {
        consumerSource = source
    }

    private var consumerSource: String? = null

    fun file(path: String): File = directory.resolve(path).apply { parentFile.mkdirs() }

    fun build(vararg tasks: String): BuildResult = runner(*tasks).build()

    fun buildAndFail(vararg tasks: String): BuildResult = runner(*tasks).buildAndFail()

    private fun runner(vararg tasks: String): GradleRunner {
        writeBuildFiles()
        return GradleRunner.create()
            .withProjectDir(directory)
            .apply { if (!usePublishedPlugin) withPluginClasspath() }
            .withArguments(*tasks, "--stacktrace", "--configuration-cache")
            .forwardOutput()
    }

    private fun writeBuildFiles() {
        val runtimeRepository = repository("jargon.runtimeRepository")
        val pluginRepository = repository("jargon.pluginRepository")
        val pluginManagement = if (usePublishedPlugin) {
            """
            pluginManagement {
                repositories {
                    maven { url = uri("$pluginRepository") }
                    maven { url = uri("$runtimeRepository") }
                    gradlePluginPortal()
                    mavenCentral()
                }
            }
            """
        } else {
            ""
        }
        file("settings.gradle.kts").writeText(
            """
            $pluginManagement
            dependencyResolutionManagement {
                repositories {
                    maven { url = uri("$runtimeRepository") }
                    mavenCentral()
                }
            }
            rootProject.name = "fixture"
            ${if (consumerSource != null) "include(\":consumer\")" else ""}
            """.trimIndent(),
        )
        consumerSource?.let { source ->
            file("consumer/build.gradle.kts").writeText(
                """
                plugins {
                    kotlin("multiplatform")
                }

                kotlin {
                    jvm()
                    sourceSets {
                        jvmMain.dependencies {
                            implementation(project(":"))
                        }
                    }
                }
                """.trimIndent(),
            )
            file("consumer/src/jvmMain/kotlin/Consumer.kt").writeText(source)
        }
        file("gradle.properties").writeText("org.gradle.jvmargs=-Xmx1g -Dfile.encoding=UTF-8\n")
        val versions = if (usePublishedPlugin) {
            System.getProperty("jargon.kotlinVersion") to System.getProperty("jargon.version")
        } else {
            null
        }
        file("build.gradle.kts").writeText(
            """
            plugins {
                kotlin("multiplatform") ${versions?.let { "version \"${it.first}\"" } ?: ""}
                id("io.github.sebastienrussell.jargon") ${versions?.let { "version \"${it.second}\"" } ?: ""}
            }

            kotlin {
                jvm()
                sourceSets {
                    jvmTest.dependencies {
                        implementation(kotlin("test"))
                    }
                }
            }

            jargon {
            $jargonBlock
            }
            """.trimIndent(),
        )
    }

    private fun repository(property: String) = System.getProperty(property).replace(File.separatorChar, '/')
}
