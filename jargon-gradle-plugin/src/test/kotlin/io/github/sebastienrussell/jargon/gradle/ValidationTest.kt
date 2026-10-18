package io.github.sebastienrussell.jargon.gradle

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.doesNotContain
import assertk.assertions.isEqualTo
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ValidationTest {

    @TempDir
    lateinit var directory: File

    private val fixture by lazy { FixtureProject(directory) }

    @Test
    fun `a Key that is not lowerCamelCase fails the build`() {
        fixture.translations(
            """
            {
              "welcome_text": { "en": "a" },
              "Welcome": { "en": "b" },
              "1st": { "en": "c" },
              "kebab-case": { "en": "d" },
              "onboarding..title": { "en": "e" },
              "onboarding.Title": { "en": "f" },
              "trailing.": { "en": "g" }
            }
            """.trimIndent(),
        )

        val output = fixture.buildAndFail("generateJargon").output

        for (key in listOf("welcome_text", "Welcome", "1st", "kebab-case", "onboarding..title", "onboarding.Title", "trailing.")) {
            assertThat(output).contains("Key '$key': a Key must be in lowerCamelCase")
        }
    }

    @Test
    fun `a Key segment that is a Kotlin keyword fails the build`() {
        fixture.translations(
            """
            { "class": { "en": "a" }, "onboarding.in": { "en": "b" } }
            """.trimIndent(),
        )

        val output = fixture.buildAndFail("generateJargon").output

        assertThat(output).contains("Key 'class': 'class' is a Kotlin keyword")
        assertThat(output).contains("Key 'onboarding.in': 'in' is a Kotlin keyword")
    }

    @Test
    fun `an invalid Locale tag fails the build`() {
        fixture.translations(
            """
            { "save": { "en": "Save", "francais": "Enregistrer", "fr_CA": "Enregistrer" } }
            """.trimIndent(),
        )

        val output = fixture.buildAndFail("generateJargon").output

        assertThat(output).contains("Key 'save', Locale 'francais': invalid Locale tag")
        assertThat(output).contains("Key 'save', Locale 'fr_CA': invalid Locale tag")
    }

    @Test
    fun `the same Locale written twice fails the build`() {
        fixture.translations(
            """
            { "save": { "en": "Save", "fr-CA": "Enregistrer", "fr-ca": "Sauvegarder" } }
            """.trimIndent(),
        )

        val output = fixture.buildAndFail("generateJargon").output

        assertThat(output).contains("Key 'save', Locale 'fr-ca'")
        assertThat(output).contains("same Locale as 'fr-CA'")
    }

    @Test
    fun `a Key or a Locale declared twice fails the build without hiding other errors`() {
        fixture.translations(
            """
            {
              "save": { "en": "Save" },
              "cancel": { "en": "Cancel", "fr": "Annuler", "fr": "Abandonner" },
              "save": { "en": "Save now" },
              "welcome_text": { "en": "Welcome" }
            }
            """.trimIndent(),
        )

        val output = fixture.buildAndFail("generateJargon").output

        assertThat(output).contains("Key 'save': declared twice")
        assertThat(output).contains("Key 'cancel', Locale 'fr': declared twice")
        assertThat(output).contains("Key 'welcome_text'")
        assertThat(output).doesNotContain("not valid JSON")
    }

    @Test
    fun `a Locale declared twice is reported even when its first Translation is misshapen`() {
        fixture.translations("""{ "save": { "en": "Save", "fr": 1, "fr": "Enregistrer" } }""")

        val output = fixture.buildAndFail("generateJargon").output

        assertThat(output).contains("Key 'save', Locale 'fr': expected the Translation as a string")
        assertThat(output).contains("Key 'save', Locale 'fr': declared twice")
    }

    @Test
    fun `a Key without Default locale Translation fails the build`() {
        fixture.translations(
            """
            { "save": { "fr": "Enregistrer" }, "cancel": { "en": "Cancel", "fr": "Annuler" } }
            """.trimIndent(),
        )

        val output = fixture.buildAndFail("generateJargon").output

        assertThat(output).contains("Key 'save', Locale 'en': missing Translation for the Default locale")
        assertThat(output).doesNotContain("Key 'cancel'")
    }

    @Test
    fun `a missing Translation file fails the build`() {
        val output = fixture.buildAndFail("generateJargon").output

        assertThat(output).contains("Translation file not found")
        assertThat(output).contains("translations.json")
    }

    @Test
    fun `a missing Translation file is reported with the configuration errors`() {
        fixture.jargonBlock = """defaultLocale = "en""""

        val output = fixture.buildAndFail("generateJargon").output

        assertThat(output).contains("Translation file not found")
        assertThat(output).contains("""packageName = "com.example.app"""")
        assertThat(output).contains("Jargon found 2 error(s)")
    }

    @Test
    fun `a Translation file that is not JSON is reported with the configuration errors`() {
        fixture.translations("""{ "save": """)
        fixture.jargonBlock = """packageName = "com.example""""

        val output = fixture.buildAndFail("generateJargon").output

        assertThat(output).contains("not valid JSON")
        assertThat(output).contains("""defaultLocale = "en"""")
        assertThat(output).contains("Jargon found 2 error(s)")
    }

    @Test
    fun `a Translation file that is not JSON fails the build`() {
        fixture.translations("""{ "save": { "en": "Save" }""")

        val output = fixture.buildAndFail("generateJargon").output

        assertThat(output).contains("not valid JSON")
        assertThat(output).contains("line 1")
    }

    @Test
    fun `a Translation file with the wrong shape fails the build`() {
        fixture.translations(
            """
            { "save": "Save", "cancel": { "en": 42 } }
            """.trimIndent(),
        )

        val output = fixture.buildAndFail("generateJargon").output

        assertThat(output).contains("Key 'save': expected an object mapping each Locale to its Translation, found a string")
        assertThat(output).contains("Key 'cancel', Locale 'en': expected the Translation as a string, found a number")
    }

    @Test
    fun `a Translation file that is not an object fails the build`() {
        fixture.translations("""[ "Save" ]""")

        val output = fixture.buildAndFail("generateJargon").output

        assertThat(output).contains("its root is an array")
    }

    @Test
    fun `a missing packageName fails the build with what to add`() {
        fixture.translations("""{ "save": { "en": "Save" } }""")
        fixture.jargonBlock = """defaultLocale = "en""""

        val output = fixture.buildAndFail("generateJargon").output

        assertThat(output).contains("packageName")
        assertThat(output).contains("""packageName = "com.example.app"""")
    }

    @Test
    fun `a missing defaultLocale fails the build with what to add`() {
        fixture.translations("""{ "save": { "en": "Save" } }""")
        fixture.jargonBlock = """packageName = "com.example""""

        val output = fixture.buildAndFail("generateJargon").output

        assertThat(output).contains("defaultLocale")
        assertThat(output).contains("""defaultLocale = "en"""")
    }

    @Test
    fun `an invalid defaultLocale or packageName fails the build`() {
        fixture.translations("""{ "save": { "en": "Save" } }""")
        fixture.jargonBlock = """
            packageName = "com.my-app"
            defaultLocale = "english"
        """.trimIndent()

        val output = fixture.buildAndFail("generateJargon").output

        assertThat(output).contains("defaultLocale 'english' is not a valid Locale tag")
        assertThat(output).contains("packageName 'com.my-app' is not a valid Kotlin package name")
    }

    @Test
    fun `a missing Translation for another Supported locale is a warning`() {
        fixture.translations(
            """
            { "save": { "en": "Save", "fr": "Enregistrer" }, "cancel": { "en": "Cancel" } }
            """.trimIndent(),
        )

        val result = fixture.build("generateJargon")

        assertThat(result.task(":generateJargon")?.outcome).isEqualTo(TaskOutcome.SUCCESS)
        assertThat(result.output).contains("Key 'cancel', Locale 'fr': missing Translation")
    }

    @Test
    fun `warnings stay visible as a summary while the Translation file is unchanged`() {
        fixture.translations(
            """
            { "save": { "en": "Save", "fr": "Enregistrer" }, "cancel": { "en": "Cancel" }, "retry": { "en": "Retry" } }
            """.trimIndent(),
        )
        fixture.build("generateJargon")

        val unchanged = fixture.build("generateJargon")

        assertThat(unchanged.task(":generateJargon")?.outcome).isEqualTo(TaskOutcome.UP_TO_DATE)
        assertThat(unchanged.output).doesNotContain("Key 'cancel', Locale 'fr'")
        assertThat(unchanged.output).contains("2 warning(s)")
        assertThat(unchanged.output).contains("jargon-warnings.txt")
    }

    @Test
    fun `warnings are listed in full again once the Translation file changes`() {
        fixture.translations("""{ "save": { "en": "Save", "fr": "Enregistrer" }, "cancel": { "en": "Cancel" } }""")
        fixture.build("generateJargon")
        fixture.translations("""{ "save": { "en": "Save", "fr": "Enregistrer" }, "retry": { "en": "Retry" } }""")

        val changed = fixture.build("generateJargon")

        assertThat(changed.output).contains("Key 'retry', Locale 'fr': missing Translation")
    }

    @Test
    fun `a missing Translation for another Supported locale is an error in strict mode`() {
        fixture.translations(
            """
            { "save": { "en": "Save", "fr": "Enregistrer" }, "cancel": { "en": "Cancel" } }
            """.trimIndent(),
        )
        fixture.jargonBlock += "\nstrict = true"

        val output = fixture.buildAndFail("generateJargon").output

        assertThat(output).contains("Key 'cancel', Locale 'fr': missing Translation")
        assertThat(output).contains("strict")
    }

    @Test
    fun `every error is reported at once`() {
        fixture.translations(
            """
            {
              "welcome_text": { "en": "a" },
              "save": { "fr": "Enregistrer" },
              "greeting": { "en": "Hello {name}", "fr": "Bonjour {nom}" },
              "price": { "en": "5 }" },
              "color": { "en": "Color", "francais": "Couleur" }
            }
            """.trimIndent(),
        )

        val output = fixture.buildAndFail("generateJargon").output

        assertThat(output).contains("Key 'welcome_text'")
        assertThat(output).contains("Key 'save', Locale 'en'")
        assertThat(output).contains("Key 'greeting'")
        assertThat(output).contains("Key 'price', Locale 'en'")
        assertThat(output).contains("Key 'color', Locale 'francais'")
    }
}
