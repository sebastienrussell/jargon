package io.github.sebastienrussell.jargon.gradle

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.isEqualTo
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class IncrementalityTest {

    @TempDir
    lateinit var directory: File

    private val fixture by lazy { FixtureProject(directory) }

    private fun generationOutcome() = fixture.build("generateJargon").task(":generateJargon")?.outcome

    @Test
    fun `generation is up to date when nothing changes`() {
        fixture.translations("""{ "save": { "en": "Save" } }""")

        assertThat(generationOutcome()).isEqualTo(TaskOutcome.SUCCESS)
        assertThat(generationOutcome()).isEqualTo(TaskOutcome.UP_TO_DATE)
    }

    @Test
    fun `generation runs again when the Translation file changes`() {
        fixture.translations("""{ "save": { "en": "Save" } }""")
        generationOutcome()

        fixture.translations("""{ "save": { "en": "Save now" } }""")

        assertThat(generationOutcome()).isEqualTo(TaskOutcome.SUCCESS)
    }

    @Test
    fun `generation runs again when a DSL option changes`() {
        fixture.translations("""{ "save": { "en": "Save" } }""")
        generationOutcome()

        fixture.jargonBlock += "\nobjectName = \"Strings\""
        assertThat(generationOutcome()).isEqualTo(TaskOutcome.SUCCESS)

        fixture.jargonBlock += "\nvisibility = \"internal\""
        assertThat(generationOutcome()).isEqualTo(TaskOutcome.SUCCESS)

        fixture.jargonBlock += "\nstrict = true"
        assertThat(generationOutcome()).isEqualTo(TaskOutcome.SUCCESS)
    }

    @Test
    fun `the configuration cache is stored and reused`() {
        fixture.translations("""{ "save": { "en": "Save" } }""")

        assertThat(fixture.build("generateJargon").output).contains("Configuration cache entry stored")
        assertThat(fixture.build("generateJargon").output).contains("Configuration cache entry reused")
    }

    @Test
    fun `IDE import generates the Accessors`() {
        fixture.translations("""{ "save": { "en": "Save" } }""")

        val result = fixture.build("prepareKotlinIdeaImport")

        assertThat(result.task(":generateJargon")?.outcome).isEqualTo(TaskOutcome.SUCCESS)
    }
}
