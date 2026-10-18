package io.github.sebastienrussell.jargon.gradle

import io.github.sebastienrussell.jargon.LocaleTag

/** The Locale tag rule, taken from the runtime's [LocaleTag] so that the build accepts exactly what it can parse. */
internal object LocaleTags {
    const val EXPECTED = "expected a BCP 47 language with an optional region, like 'fr' or 'fr-CA'"

    /** The canonical form of [tag] (`fr-CA` for `FR-ca`), or `null` if it is not a valid Locale tag. */
    fun normalize(tag: String): String? = LocaleTag.parseOrNull(tag)?.value
}
