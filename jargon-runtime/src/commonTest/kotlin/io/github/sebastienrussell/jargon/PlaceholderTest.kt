package io.github.sebastienrussell.jargon

import kotlin.test.Test
import kotlin.test.assertEquals

class PlaceholderTest {

    private val en = LocaleTag.parse("en")
    private val fr = LocaleTag.parse("fr")

    private val resolver = LocaleResolver(defaultLocale = en, supportedLocales = setOf(en, fr))

    private fun key(vararg translations: Pair<LocaleTag, String>) = KeyTranslations(resolver, mapOf(*translations))

    @Test
    fun `a Placeholder is replaced by its value`() {
        val greeting = key(en to "Hello {name}!")

        assertEquals("Hello Seb!", greeting.translate(en, "name" to "Seb"))
    }

    @Test
    fun `a repeated Placeholder is replaced everywhere`() {
        val echo = key(en to "{word}, {word}, {word}")

        assertEquals("hey, hey, hey", echo.translate(en, "word" to "hey"))
    }

    @Test
    fun `Placeholders may come in a different order in each Locale`() {
        val fullName = key(en to "{first} {last}", fr to "{last}, {first}")

        assertEquals("Ada Lovelace", fullName.translate(en, "first" to "Ada", "last" to "Lovelace"))
        assertEquals("Lovelace, Ada", fullName.translate(fr, "first" to "Ada", "last" to "Lovelace"))
    }

    @Test
    fun `doubled braces are literal braces`() {
        val code = key(en to "Use {{name}} to insert {name}, and }} or {{ alone")

        assertEquals("Use {name} to insert Seb, and } or { alone", code.translate(en, "name" to "Seb"))
    }

    @Test
    fun `doubled braces are literal in a Translation without Placeholder`() {
        val braces = key(en to "{{}}")

        assertEquals("{}", braces.translate(en))
    }

    @Test
    fun `a value is inserted literally without interpreting its braces`() {
        val greeting = key(en to "Hello {name}!")

        assertEquals("Hello {name}!", greeting.translate(en, "name" to "{name}"))
        assertEquals("Hello {{x}}!", greeting.translate(en, "name" to "{{x}}"))
        assertEquals("Hello }{!", greeting.translate(en, "name" to "}{"))
    }

    @Test
    fun `unicode and emoji and empty values are inserted as is`() {
        val greeting = key(en to "Hello {name}!")

        assertEquals("Hello Zoë 👋🏽!", greeting.translate(en, "name" to "Zoë 👋🏽"))
        assertEquals("Hello 東京!", greeting.translate(en, "name" to "東京"))
        assertEquals("Hello !", greeting.translate(en, "name" to ""))
    }
}
