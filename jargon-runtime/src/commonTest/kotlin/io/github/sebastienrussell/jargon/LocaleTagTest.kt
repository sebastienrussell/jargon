package io.github.sebastienrussell.jargon

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class LocaleTagTest {

    @Test
    fun `a language alone is a valid Locale`() {
        assertEquals("en", LocaleTag.parse("en").value)
        assertEquals("fr", LocaleTag.parse("fr").value)
    }

    @Test
    fun `a language with a region is a valid Locale`() {
        assertEquals("fr-CA", LocaleTag.parse("fr-CA").value)
        assertEquals("es-419", LocaleTag.parse("es-419").value)
    }

    @Test
    fun `case is normalised to lowercase language and uppercase region`() {
        assertEquals("fr-CA", LocaleTag.parse("FR-ca").value)
        assertEquals(LocaleTag.parse("fr-CA"), LocaleTag.parse("fr-ca"))
    }

    @Test
    fun `a typo is not a Locale`() {
        assertNull(LocaleTag.parseOrNull("francais"))
        assertFailsWith<IllegalArgumentException> { LocaleTag.parse("francais") }
    }

    @Test
    fun `malformed tags are rejected`() {
        val invalid = listOf("", " ", "f", "fr-", "-CA", "fr_CA", "fr-C", "fr-CAN", "fr-12", "fr-CA-x", "fr CA", "é", "1r")
        for (tag in invalid) {
            assertNull(LocaleTag.parseOrNull(tag), "'$tag' should be rejected")
        }
    }
}
