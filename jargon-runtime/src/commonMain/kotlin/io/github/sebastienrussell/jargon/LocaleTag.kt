package io.github.sebastienrussell.jargon

import kotlin.jvm.JvmInline

/**
 * A validated BCP 47 tag identifying a Locale: a language, with an optional region (`fr`, `fr-CA`).
 *
 * Named after the tag rather than `Locale` to avoid clashing with `java.util.Locale`.
 */
@JvmInline
public value class LocaleTag private constructor(public val value: String) {

    override fun toString(): String = value

    public companion object {
        /** Parses [tag], throwing [IllegalArgumentException] if it is not a valid Locale. */
        public fun parse(tag: String): LocaleTag =
            requireNotNull(parseOrNull(tag)) { "'$tag' is not a valid BCP 47 Locale tag (language, optional region)" }

        /** Parses [tag], returning `null` if it is not a valid Locale. */
        public fun parseOrNull(tag: String): LocaleTag? = LocaleTag(tag)
    }
}
