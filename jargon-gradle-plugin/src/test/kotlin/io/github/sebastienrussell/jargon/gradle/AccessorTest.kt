package io.github.sebastienrussell.jargon.gradle

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class AccessorTest {

    @TempDir
    lateinit var directory: File

    @Test
    fun `a Key without Placeholder is a property returning the Default locale Translation`() {
        val fixture = FixtureProject(directory)
        fixture.translations(
            """
            { "welcomeText": { "en": "Welcome to my app", "fr": "Bienvenue sur mon application" } }
            """.trimIndent(),
        )
        fixture.fixtureTest(
            """
            @Test fun welcomeText() {
                assertEquals("Welcome to my app", Jargon.welcomeText)
            }
            """,
        )

        val result = fixture.build("jvmTest")

        assertThat(result.task(":jvmTest")?.outcome).isEqualTo(TaskOutcome.SUCCESS)
    }
}
