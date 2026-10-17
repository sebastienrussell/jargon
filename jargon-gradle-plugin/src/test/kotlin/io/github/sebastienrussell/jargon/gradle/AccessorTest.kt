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
                java.util.Locale.setDefault(java.util.Locale.JAPANESE) // Not supported: the Default locale applies.
                assertEquals("Welcome to my app", Jargon.welcomeText)
            }
            """,
        )

        val result = fixture.build("jvmTest")

        assertThat(result.task(":jvmTest")?.outcome).isEqualTo(TaskOutcome.SUCCESS)
    }

    @Test
    fun `an explicit Locale follows the Fallback chain`() {
        val fixture = FixtureProject(directory)
        fixture.translations(
            """
            {
              "color": { "en": "Color", "fr": "Couleur", "fr-CA": "Couleur (Québec)" },
              "save": { "en": "Save", "fr": "Enregistrer" },
              "beta": { "en": "Beta" }
            }
            """.trimIndent(),
        )
        fixture.fixtureTest(
            """
            @Test fun regionTranslation() {
                assertEquals("Couleur (Québec)", Jargon.color(locale = LocaleTag.parse("fr-CA")))
            }

            @Test fun regionFallsBackToLanguage() {
                assertEquals("Enregistrer", Jargon.save(locale = LocaleTag.parse("fr-CA")))
            }

            @Test fun languageFallsBackToDefaultLocale() {
                assertEquals("Beta", Jargon.beta(locale = LocaleTag.parse("fr-CA")))
                assertEquals("Beta", Jargon.beta(locale = LocaleTag.parse("fr")))
            }

            @Test fun unsupportedLocaleFallsBackToDefaultLocale() {
                assertEquals("Save", Jargon.save(locale = LocaleTag.parse("de")))
            }
            """,
        )

        val result = fixture.build("jvmTest")

        assertThat(result.task(":jvmTest")?.outcome).isEqualTo(TaskOutcome.SUCCESS)
    }

    @Test
    fun `Locales holds a constant for every Supported locale`() {
        val fixture = FixtureProject(directory)
        fixture.translations(
            """
            {
              "color": { "en": "Color", "fr-CA": "Couleur (Québec)" },
              "save": { "en": "Save", "fr": "Enregistrer", "es-419": "Guardar" }
            }
            """.trimIndent(),
        )
        fixture.fixtureTest(
            """
            @Test fun locales() {
                assertEquals(LocaleTag.parse("en"), Jargon.Locales.EN)
                assertEquals(LocaleTag.parse("fr"), Jargon.Locales.FR)
                assertEquals(LocaleTag.parse("fr-CA"), Jargon.Locales.FR_CA)
                assertEquals(LocaleTag.parse("es-419"), Jargon.Locales.ES_419)
                assertEquals("Guardar", Jargon.save(locale = Jargon.Locales.ES_419))
            }
            """,
        )

        val result = fixture.build("jvmTest")

        assertThat(result.task(":jvmTest")?.outcome).isEqualTo(TaskOutcome.SUCCESS)
    }
}
