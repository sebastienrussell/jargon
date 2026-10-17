package io.github.sebastienrussell.jargon

import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages

internal actual fun platformPreferredLocaleTags(): List<String> =
    NSLocale.preferredLanguages.filterIsInstance<String>()
