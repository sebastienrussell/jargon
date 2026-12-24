package io.github.sebastienrussell.jargon.gradle

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.zip.ZipFile

class PublicationTest {

    @TempDir
    lateinit var directory: File

    @Test
    fun `an external project applies the published plugin by its id and version`() {
        val fixture = FixtureProject(directory)
        fixture.usePublishedPlugin = true
        fixture.translations("""{ "greeting": { "en": "Hello {name}", "fr": "Bonjour {name}" } }""")
        fixture.fixtureTest(
            """
            @Test fun greeting() {
                assertEquals("Bonjour Seb", Jargon.greeting(name = "Seb", locale = Jargon.Locales.FR))
            }
            """,
        )

        val result = fixture.build("jvmTest")

        assertThat(result.task(":jvmTest")?.outcome).isEqualTo(TaskOutcome.SUCCESS)
    }

    /** Java 17 is the oldest version that runs Gradle 9, whatever the JDK that built the plugin. */
    @Test
    fun `the published plugin runs on Java 17`() {
        val version = System.getProperty("jargon.version")
        val published = File(System.getProperty("jargon.pluginRepository"))
            .resolve("io/github/sebastienrussell/jargon-gradle-plugin/$version")
        val metadata = published.resolve("jargon-gradle-plugin-$version.module").readText()
        val classFile = ZipFile(published.resolve("jargon-gradle-plugin-$version.jar")).use { jar ->
            jar.getInputStream(jar.getEntry("io/github/sebastienrussell/jargon/gradle/JargonPlugin.class")).readBytes()
        }

        val declaredVersions = Regex("\"org\\.gradle\\.jvm\\.version\": (\\d+)").findAll(metadata)
            .map { it.groupValues[1] }.toSet()
        assertThat(declaredVersions).isEqualTo(setOf("17"))
        // The major version of the class file format, in its eighth byte.
        assertThat(classFile[7].toInt()).isEqualTo(JAVA_17_CLASS_FILE)
    }

    private companion object {
        const val JAVA_17_CLASS_FILE = 61
    }
}
