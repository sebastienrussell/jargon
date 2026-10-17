package io.github.sebastienrussell.jargon.gradle

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.isEqualTo
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class GroupTest {

    @TempDir
    lateinit var directory: File

    private val fixture by lazy { FixtureProject(directory) }

    @Test
    fun `Groups become nested objects`() {
        fixture.translations(
            """
            {
              "title": { "en": "Home" },
              "onboarding.title": { "en": "Welcome", "fr": "Bienvenue" },
              "onboarding.greeting": { "en": "Hi {name}" },
              "settings.account.title": { "en": "Account", "fr": "Compte" },
              "settings.account.delete.confirm": { "en": "Delete {email}?" },
              "settings.title": { "en": "Settings" }
            }
            """.trimIndent(),
        )
        fixture.fixtureTest(
            """
            private val en = LocaleTag.parse("en")
            private val fr = LocaleTag.parse("fr")

            @Test fun singleGroup() {
                assertEquals("Home", Jargon.title(en))
                assertEquals("Bienvenue", Jargon.onboarding.title(fr))
                assertEquals("Hi Seb", Jargon.onboarding.greeting(name = "Seb", locale = en))
            }

            @Test fun nestedGroups() {
                assertEquals("Compte", Jargon.settings.account.title(fr))
                assertEquals("Delete a@b.c?", Jargon.settings.account.delete.confirm(email = "a@b.c", locale = en))
                assertEquals("Settings", Jargon.settings.title(en))
            }

            @Test fun groupsShareTheEffectiveLocale() {
                JargonLocale.current = fr
                try {
                    assertEquals("Compte", Jargon.settings.account.title)
                } finally {
                    JargonLocale.current = null
                }
            }
            """,
        )

        val result = fixture.build("jvmTest")

        assertThat(result.task(":jvmTest")?.outcome).isEqualTo(TaskOutcome.SUCCESS)
    }

    @Test
    fun `JSON nesting does not make a Group`() {
        fixture.translations(
            """
            { "onboarding": { "title": { "en": "Welcome" } } }
            """.trimIndent(),
        )

        val result = fixture.buildAndFail("generateJargon")

        assertThat(result.output).contains("Key 'onboarding'")
    }

    @Test
    fun `a name that is both a Key and a Group fails the build`() {
        fixture.translations(
            """
            {
              "onboarding": { "en": "Onboarding" },
              "onboarding.title": { "en": "Welcome" },
              "settings.account": { "en": "Account" },
              "settings.account.title": { "en": "Account settings" }
            }
            """.trimIndent(),
        )

        val result = fixture.buildAndFail("generateJargon")

        assertThat(result.output).contains("'onboarding'")
        assertThat(result.output).contains("'onboarding.title'")
        assertThat(result.output).contains("'settings.account'")
        assertThat(result.output).contains("'settings.account.title'")
        assertThat(result.output).contains("both a Key and a Group")
    }
}
