package io.github.sebastienrussell.jargon.gradle

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.isEqualTo
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class PlaceholderTest {

    @TempDir
    lateinit var directory: File

    private val fixture by lazy { FixtureProject(directory) }

    @Test
    fun `a Key with Placeholders is a function with named String parameters`() {
        fixture.translations(
            """
            {
              "greeting": { "en": "Hello {name}!", "fr": "Bonjour {name} !" },
              "fullName": { "en": "{first} {last}", "fr": "{last}, {first}" },
              "echo": { "en": "{word}, {word}!" },
              "braces": { "en": "{{{name}}} in {{braces}}" },
              "literalOnly": { "en": "{{}}" },
              "kotlinSyntax": { "en": "${'$'}x \\n \" {name}" }
            }
            """.trimIndent(),
        )
        fixture.fixtureTest(
            """
            private val en = LocaleTag.parse("en")
            private val fr = LocaleTag.parse("fr")

            @Test fun namedParameters() {
                assertEquals("Hello Seb!", Jargon.greeting(name = "Seb", locale = en))
                assertEquals("Bonjour Seb !", Jargon.greeting(name = "Seb", locale = fr))
            }

            @Test fun parametersFollowTheDefaultLocaleOrder() {
                assertEquals("Ada Lovelace", Jargon.fullName("Ada", "Lovelace", en))
                assertEquals("Lovelace, Ada", Jargon.fullName("Ada", "Lovelace", fr))
            }

            @Test fun repeatedPlaceholder() {
                assertEquals("hey, hey!", Jargon.echo(word = "hey", locale = en))
            }

            @Test fun literalBraces() {
                assertEquals("{Seb} in {braces}", Jargon.braces(name = "Seb", locale = en))
                assertEquals("{}", Jargon.literalOnly)
            }

            @Test fun kotlinSyntaxIsNotInterpreted() {
                assertEquals("\${'$'}x \\n \" Seb", Jargon.kotlinSyntax(name = "Seb", locale = en))
            }

            @Test fun valuesAreInsertedLiterally() {
                assertEquals("Hello {name}!", Jargon.greeting(name = "{name}", locale = en))
            }
            """,
        )

        val result = fixture.build("jvmTest")

        assertThat(result.task(":jvmTest")?.outcome).isEqualTo(TaskOutcome.SUCCESS)
    }

    @Test
    fun `Placeholders that differ between Locales fail the build`() {
        fixture.translations(
            """
            { "greeting": { "en": "Hello {name}", "fr": "Bonjour {nom}", "fr-CA": "Allô {name}" } }
            """.trimIndent(),
        )

        val result = fixture.buildAndFail("generateJargon")

        assertThat(result.output).contains("Key 'greeting'")
        assertThat(result.output).contains("Locale 'fr'")
        assertThat(result.output).contains("{nom}")
        assertThat(result.output).contains("same Placeholders")
    }

    @Test
    fun `a lone brace fails the build`() {
        fixture.translations(
            """
            { "price": { "en": "Price: 5} USD", "fr": "Prix : {amount" } }
            """.trimIndent(),
        )

        val result = fixture.buildAndFail("generateJargon")

        assertThat(result.output).contains("Key 'price', Locale 'en'")
        assertThat(result.output).contains("Key 'price', Locale 'fr'")
        assertThat(result.output).contains("'}}'")
    }

    @Test
    fun `an invalid Placeholder name fails the build`() {
        fixture.translations(
            """
            {
              "a": { "en": "{first_name}" },
              "b": { "en": "{Name}" },
              "c": { "en": "{}" },
              "d": { "en": "{in}" },
              "e": { "en": "{locale}" }
            }
            """.trimIndent(),
        )

        val result = fixture.buildAndFail("generateJargon")

        assertThat(result.output).contains("Key 'a', Locale 'en': invalid Placeholder name 'first_name'")
        assertThat(result.output).contains("Key 'b', Locale 'en': invalid Placeholder name 'Name'")
        assertThat(result.output).contains("Key 'c', Locale 'en': invalid Placeholder name ''")
        assertThat(result.output).contains("Key 'd', Locale 'en': invalid Placeholder name 'in'")
        assertThat(result.output).contains("Key 'e', Locale 'en': invalid Placeholder name 'locale'")
    }
}
