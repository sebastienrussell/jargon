package io.github.sebastienrussell.jargon.gradle

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.isEqualTo
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class OptionsTest {

    @TempDir
    lateinit var directory: File

    private val fixture by lazy { FixtureProject(directory) }

    private val translations = """
        { "welcomeText": { "en": "Welcome" }, "onboarding.title": { "en": "Start" } }
    """.trimIndent()

    @Test
    fun `objectName renames the generated object`() {
        fixture.translations(translations)
        fixture.jargonBlock += "\nobjectName = \"Strings\""
        fixture.fixtureTest(
            """
            @Test fun renamed() {
                assertEquals("Welcome", Strings.welcomeText(Strings.Locales.EN))
                assertEquals("Start", Strings.onboarding.title(Strings.Locales.EN))
            }
            """,
        )

        val result = fixture.build("jvmTest")

        assertThat(result.task(":jvmTest")?.outcome).isEqualTo(TaskOutcome.SUCCESS)
    }

    @Test
    fun `an invalid objectName fails the build`() {
        fixture.translations(translations)
        fixture.jargonBlock += "\nobjectName = \"my-strings\""

        val output = fixture.buildAndFail("generateJargon").output

        assertThat(output).contains("objectName 'my-strings'")
    }

    @Test
    fun `generated code is public by default, so other modules can use it`() {
        fixture.translations(translations)
        fixture.consumerModule(
            """
            import com.example.Jargon

            fun title(): String = Jargon.onboarding.title(Jargon.Locales.EN)
            """.trimIndent(),
        )

        val result = fixture.build(":consumer:compileKotlinJvm")

        assertThat(result.task(":consumer:compileKotlinJvm")?.outcome).isEqualTo(TaskOutcome.SUCCESS)
    }

    @Test
    fun `internal visibility hides the generated code from other modules`() {
        fixture.translations(translations)
        fixture.jargonBlock += "\nvisibility = \"internal\""
        fixture.fixtureTest(
            """
            @Test fun usableInItsOwnModule() {
                assertEquals("Start", Jargon.onboarding.title(Jargon.Locales.EN))
            }
            """,
        )
        fixture.consumerModule(
            """
            import com.example.Jargon

            fun title(): String = Jargon.onboarding.title(Jargon.Locales.EN)
            """.trimIndent(),
        )

        assertThat(fixture.build(":jvmTest").task(":jvmTest")?.outcome).isEqualTo(TaskOutcome.SUCCESS)
        val output = fixture.buildAndFail(":consumer:compileKotlinJvm").output
        assertThat(output).contains("internal")
    }

    @Test
    fun `an invalid visibility fails the build`() {
        fixture.translations(translations)
        fixture.jargonBlock += "\nvisibility = \"private\""

        val output = fixture.buildAndFail("generateJargon").output

        assertThat(output).contains("visibility 'private'")
        assertThat(output).contains("'public' or 'internal'")
    }

    @Test
    fun `translationFile reads the Translation file from another location`() {
        fixture.translationFilePath = "i18n/strings.json"
        fixture.translations("""{ "welcomeText": { "en": "Welcome from i18n" } }""")
        fixture.jargonBlock += "\ntranslationFile = file(\"i18n/strings.json\")"
        fixture.fixtureTest(
            """
            @Test fun movedFile() {
                assertEquals("Welcome from i18n", Jargon.welcomeText(Jargon.Locales.EN))
            }
            """,
        )

        val result = fixture.build("jvmTest")

        assertThat(result.task(":jvmTest")?.outcome).isEqualTo(TaskOutcome.SUCCESS)
    }
}
