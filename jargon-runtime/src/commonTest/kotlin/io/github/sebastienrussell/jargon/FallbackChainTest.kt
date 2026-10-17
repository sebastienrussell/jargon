package io.github.sebastienrussell.jargon

import kotlin.test.Test
import kotlin.test.assertEquals

class FallbackChainTest {

    private val en = LocaleTag.parse("en")
    private val fr = LocaleTag.parse("fr")
    private val frCA = LocaleTag.parse("fr-CA")
    private val de = LocaleTag.parse("de")

    private val resolver = LocaleResolver(defaultLocale = en, supportedLocales = setOf(en, fr, frCA))

    private fun key(vararg translations: Pair<LocaleTag, String>) = KeyTranslations(resolver, mapOf(*translations))

    @Test
    fun `the region Translation is used when it exists`() {
        val key = key(en to "Color", fr to "Couleur", frCA to "Couleur (Québec)")

        assertEquals("Couleur (Québec)", key.translate(locale = frCA))
    }

    @Test
    fun `a region without Translation falls back to its language`() {
        val key = key(en to "Color", fr to "Couleur")

        assertEquals("Couleur", key.translate(locale = frCA))
    }

    @Test
    fun `a language without Translation falls back to the Default locale`() {
        val key = key(en to "Color")

        assertEquals("Color", key.translate(locale = frCA))
        assertEquals("Color", key.translate(locale = fr))
    }

    @Test
    fun `an unsupported Locale falls back to the Default locale`() {
        val key = key(en to "Color", fr to "Couleur")

        assertEquals("Color", key.translate(locale = de))
        assertEquals("Color", key.translate(locale = LocaleTag.parse("de-CH")))
    }

    @Test
    fun `a language Locale does not pick one of its regions`() {
        val key = key(en to "Color", frCA to "Couleur (Québec)")

        assertEquals("Color", key.translate(locale = fr))
    }
}
