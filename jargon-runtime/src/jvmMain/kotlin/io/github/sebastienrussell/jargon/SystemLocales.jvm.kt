package io.github.sebastienrussell.jargon

import java.util.Locale

internal actual fun platformPreferredLocaleTags(): List<String> = listOf(Locale.getDefault().toLanguageTag())
