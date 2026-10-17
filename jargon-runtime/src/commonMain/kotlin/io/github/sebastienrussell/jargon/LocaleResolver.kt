package io.github.sebastienrussell.jargon

/**
 * Resolves the Locale of every Key generated from one Translation file.
 *
 * Used by the generated code: application code goes through the generated Accessors instead.
 */
public class LocaleResolver(
    public val defaultLocale: LocaleTag,
    public val supportedLocales: Set<LocaleTag>,
)
