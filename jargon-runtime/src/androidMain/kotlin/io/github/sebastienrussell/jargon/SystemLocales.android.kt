package io.github.sebastienrussell.jargon

import android.os.Build
import android.os.LocaleList
import java.util.Locale

// The default LocaleList reflects the per-app language of Android 13+, so it needs no extra code.
internal actual fun platformPreferredLocaleTags(): List<String> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        val locales = LocaleList.getDefault()
        List(locales.size()) { locales[it].toLanguageTag() }
    } else {
        listOf(Locale.getDefault().toLanguageTag())
    }
