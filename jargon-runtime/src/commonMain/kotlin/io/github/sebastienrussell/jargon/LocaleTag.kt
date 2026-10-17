package io.github.sebastienrussell.jargon

import kotlin.jvm.JvmInline

/**
 * A validated BCP 47 tag identifying a Locale: a language, with an optional region (`fr`, `fr-CA`).
 *
 * The language is normalised to lowercase and the region to uppercase, so `fr-ca` equals `fr-CA`.
 * Named after the tag rather than `Locale` to avoid clashing with `java.util.Locale`.
 */
@JvmInline
public value class LocaleTag private constructor(public val value: String) {

    /** The language alone (`fr` for `fr-CA`). */
    public val language: String get() = value.substringBefore(SEPARATOR)

    /** The region (`CA` for `fr-CA`), or `null` for a language alone. */
    public val region: String? get() = value.substringAfter(SEPARATOR, missingDelimiterValue = "").ifEmpty { null }

    override fun toString(): String = value

    public companion object {
        private const val SEPARATOR = '-'
        private val pattern = Regex("([a-zA-Z]{2,3})(?:-([a-zA-Z]{2}|[0-9]{3}))?")

        /** Parses [tag], throwing [IllegalArgumentException] if it is not a valid Locale. */
        public fun parse(tag: String): LocaleTag =
            requireNotNull(parseOrNull(tag)) {
                "'$tag' is not a valid Locale: expected a BCP 47 tag with a language and an optional region, like 'fr' or 'fr-CA'"
            }

        /** Parses [tag], returning `null` if it is not a valid Locale. */
        public fun parseOrNull(tag: String): LocaleTag? {
            val match = pattern.matchEntire(tag) ?: return null
            val (language, region) = match.destructured
            return of(language, region.ifEmpty { null })
        }

        private fun of(language: String, region: String?): LocaleTag =
            LocaleTag(if (region == null) language.lowercase() else "${language.lowercase()}$SEPARATOR${region.uppercase()}")
    }
}
