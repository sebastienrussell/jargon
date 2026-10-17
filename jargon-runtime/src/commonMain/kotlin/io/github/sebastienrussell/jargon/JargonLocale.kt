package io.github.sebastienrussell.jargon

import kotlin.concurrent.Volatile

/**
 * The forced Locale, shared by every Accessor of the app.
 *
 * Not named `Jargon`, so that it never clashes with the generated object.
 */
public object JargonLocale {
    /**
     * The Locale forced as Effective locale, typically from an in-app language picker,
     * or `null` to follow the system preferences.
     *
     * A forced Locale that is not supported resolves through the Fallback chain, down to the Default locale.
     */
    @Volatile
    public var current: LocaleTag? = null
}
