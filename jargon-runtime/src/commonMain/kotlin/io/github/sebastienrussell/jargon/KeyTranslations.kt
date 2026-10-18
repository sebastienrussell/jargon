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
        return TranslationTemplate.parse(translation).format(placeholders.toMap())
    }
}
