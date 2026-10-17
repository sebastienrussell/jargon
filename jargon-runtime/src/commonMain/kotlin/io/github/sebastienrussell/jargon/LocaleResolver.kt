package io.github.sebastienrussell.jargon

/**
 * Resolves the Locale of every Key generated from one Translation file.
 *
 * Used by the generated code: application code goes through the generated Accessors instead.
 */
public class LocaleResolver(
    public val defaultLocale: LocaleTag,
    public val supportedLocales: Set<LocaleTag>,
) {
    /** The Locales to try, in order, to find a Translation for [locale]: region, language alone, Default locale. */
    internal fun fallbackChain(locale: LocaleTag): List<LocaleTag> = buildList {
        add(locale)
        if (locale.region != null) add(LocaleTag.parse(locale.language))
        add(defaultLocale)
    }
}
