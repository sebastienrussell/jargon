package io.github.sebastienrussell.jargon

/**
 * The Translations of one Key, by Locale.
 *
 * Used by the generated code: application code goes through the generated Accessors instead (see [JargonGeneratedApi]).
 */
@JargonGeneratedApi
public class KeyTranslations(
    private val resolver: LocaleResolver,
    private val translations: Map<LocaleTag, String>,
) {
    /**
     * Returns the Translation of this Key for [locale], or for the Effective locale when [locale] is `null`,
     * following the Fallback chain, with each Placeholder replaced by its value in [placeholders].
     */
    public fun translate(locale: LocaleTag? = null, vararg placeholders: Pair<String, String>): String {
        val start = locale ?: resolver.effectiveLocale()
        val translation = resolver.fallbackChain(start).firstNotNullOf { translations[it] }
        return substitute(translation, placeholders.toMap())
    }
}

/**
 * Replaces each `{name}` of [translation] by its value, and `{{` and `}}` by literal braces.
 *
 * Values are inserted as is: a brace inside a value is never read as a Placeholder. A Placeholder without
 * value and a lone brace are kept literally, so a malformed Translation can never make an Accessor throw.
 */
internal fun substitute(translation: String, values: Map<String, String>): String = buildString {
    var index = 0
    while (index < translation.length) {
        val char = translation[index]
        val next = translation.getOrNull(index + 1)
        when {
            char == '{' && next == '{' -> {
                append('{')
                index += 2
            }
            char == '}' && next == '}' -> {
                append('}')
                index += 2
            }
            char == '{' -> {
                val end = translation.indexOf('}', startIndex = index + 1)
                val value = if (end == -1) null else values[translation.substring(index + 1, end)]
                if (value == null) {
                    append(char)
                    index++
                } else {
                    append(value)
                    index = end + 1
                }
            }
            else -> {
                append(char)
                index++
            }
        }
    }
}
