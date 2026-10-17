package io.github.sebastienrussell.jargon.gradle

/** The Locale tag rule of the runtime's `LocaleTag`, checked at build time. */
internal object LocaleTags {
    private val pattern = Regex("([a-zA-Z]{2,3})(?:-([a-zA-Z]{2}|[0-9]{3}))?")

    const val EXPECTED = "expected a BCP 47 language with an optional region, like 'fr' or 'fr-CA'"

    /** The canonical form of [tag] (`fr-CA` for `FR-ca`), or `null` if it is not a valid Locale tag. */
    fun normalize(tag: String): String? {
        val match = pattern.matchEntire(tag) ?: return null
        val (language, region) = match.destructured
        return if (region.isEmpty()) language.lowercase() else "${language.lowercase()}-${region.uppercase()}"
    }
}
