package io.github.sebastienrussell.jargon

/**
 * Resolves the Locale of every Key generated from one Translation file.
 *
 * Used by the generated code: application code goes through the generated Accessors instead (see [JargonGeneratedApi]).
 */
@JargonGeneratedApi
public class LocaleResolver(
    public val defaultLocale: LocaleTag,
    public val supportedLocales: Set<LocaleTag>,
) {
    /**
     * The Locale from which every Key is resolved: the Forced locale if any; otherwise the first system
     * preference matching a Supported locale, exactly then by its language alone; otherwise the Default locale.
     *
     * Computed on every call, so that it follows changes of the system Locale preferences without any listener.
     */
    public fun effectiveLocale(): LocaleTag =
        JargonLocale.forced
            ?: SystemLocales.preferred().firstNotNullOfOrNull(::supportedMatch)
            ?: defaultLocale

    private fun supportedMatch(preferred: LocaleTag): LocaleTag? =
        preferred.takeIf { it in supportedLocales }
            ?: LocaleTag.parse(preferred.language).takeIf { it in supportedLocales }

    /** The Locales to try, in order, to find a Translation for [locale]: region, language alone, Default locale. */
    internal fun fallbackChain(locale: LocaleTag): List<LocaleTag> = buildList {
        add(locale)
        if (locale.region != null) add(LocaleTag.parse(locale.language))
        add(defaultLocale)
    }
}
