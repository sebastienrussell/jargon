package io.github.sebastienrussell.jargon

import kotlin.concurrent.Volatile

/**
 * The Forced locale, shared by every Accessor of the app.
 *
 * Not named `Jargon`, so that it never clashes with the generated object.
 */
public object JargonLocale {
    /**
     * The Forced locale, typically chosen from an in-app language picker, which replaces the user's
     * preferences to determine the Effective locale; `null` follows the user's preferences.
     *
     * A Forced locale that is not supported resolves through the Fallback chain, down to the Default locale.
     */
    @Volatile
    public var forced: LocaleTag? = null
}
