package io.github.sebastienrussell.jargon.gradle

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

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
}
