package io.github.sebastienrussell.jargon

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class EffectiveLocaleTest {

    private val en = LocaleTag.parse("en")
    private val fr = LocaleTag.parse("fr")
    private val frCA = LocaleTag.parse("fr-CA")

    private val resolver = LocaleResolver(defaultLocale = en, supportedLocales = setOf(en, fr))

    private val greeting = KeyTranslations(resolver, mapOf(en to "Hello", fr to "Bonjour"))
    private val farewell = KeyTranslations(resolver, mapOf(en to "Goodbye"))

    private fun systemPrefers(vararg tags: String) {
        SystemLocales.preferredTags = { tags.toList() }
    }

    @AfterTest
    fun reset() {
        JargonLocale.current = null
        SystemLocales.preferredTags = SystemLocales.platformPreferredTags
    }

    @Test
    fun `the first preferred Locale that is supported wins`() {
        systemPrefers("de", "fr-CA")

        assertEquals(fr, resolver.effectiveLocale())
        assertEquals("Bonjour", greeting.translate())
    }

    @Test
    fun `an exact match is preferred to a language match`() {
        val withRegion = LocaleResolver(defaultLocale = en, supportedLocales = setOf(en, fr, frCA))
        systemPrefers("fr-CA")

        assertEquals(frCA, withRegion.effectiveLocale())
    }

    @Test
    fun `preferences are taken in order`() {
        systemPrefers("en-GB", "fr")

        assertEquals(en, resolver.effectiveLocale())
        assertEquals("Hello", greeting.translate())
    }

    @Test
    fun `no supported preference falls back to the Default locale`() {
        systemPrefers("de", "ja-JP")

        assertEquals(en, resolver.effectiveLocale())
        assertEquals("Hello", greeting.translate())
    }

    @Test
    fun `no preference at all falls back to the Default locale`() {
        systemPrefers()

        assertEquals(en, resolver.effectiveLocale())
    }

    @Test
    fun `system tags with a script or an extension or an underscore still match`() {
        systemPrefers("fr-Latn-CA-u-mu-celsius")
        assertEquals(fr, resolver.effectiveLocale())

        systemPrefers("fr_CA")
        assertEquals(fr, resolver.effectiveLocale())
    }

    @Test
    fun `unreadable system tags are skipped`() {
        systemPrefers("", "und", "%%", "fr")

        assertEquals(fr, resolver.effectiveLocale())
    }

    @Test
    fun `every Key resolves from the same Effective locale then follows its own Fallback chain`() {
        systemPrefers("fr-CA")

        assertEquals("Bonjour", greeting.translate())
        assertEquals("Goodbye", farewell.translate())
    }

    @Test
    fun `the Effective locale follows changes of the system preferences`() {
        systemPrefers("fr")
        assertEquals("Bonjour", greeting.translate())

        systemPrefers("en")
        assertEquals("Hello", greeting.translate())
    }

    @Test
    fun `a forced Locale overrides the system preferences and removing it restores them`() {
        systemPrefers("en")

        JargonLocale.current = fr
        assertEquals("Bonjour", greeting.translate())

        JargonLocale.current = null
        assertEquals("Hello", greeting.translate())
    }

    @Test
    fun `a forced region follows the Fallback chain`() {
        systemPrefers("en")
        JargonLocale.current = frCA

        assertEquals("Bonjour", greeting.translate())
        assertEquals("Goodbye", farewell.translate())
    }

    @Test
    fun `a forced Locale that is not supported falls back to the Default locale`() {
        systemPrefers("fr")
        JargonLocale.current = LocaleTag.parse("de")

        assertEquals("Hello", greeting.translate())
    }

    @Test
    fun `an explicit Locale overrides the forced Locale`() {
        JargonLocale.current = fr

        assertEquals("Hello", greeting.translate(locale = en))
    }
}
