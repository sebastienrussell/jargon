package io.github.sebastienrussell.jargon

/**
 * The Translations of one Key, by Locale.
 *
 * Used by the generated code: application code goes through the generated Accessors instead.
 */
public class KeyTranslations(
    private val resolver: LocaleResolver,
    private val translations: Map<LocaleTag, String>,
) {
    /**
     * Returns the Translation of this Key for [locale], or for the Effective locale when [locale] is `null`,
     * following the Fallback chain.
     */
    public fun translate(locale: LocaleTag? = null): String {
        val start = locale ?: resolver.effectiveLocale()
        return resolver.fallbackChain(start).firstNotNullOf { translations[it] }
    }
}
