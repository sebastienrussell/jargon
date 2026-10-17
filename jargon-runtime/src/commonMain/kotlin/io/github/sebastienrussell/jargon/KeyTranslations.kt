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
    /** Returns the Translation of this Key. */
    public fun translate(): String = translations.getValue(resolver.defaultLocale)
}
