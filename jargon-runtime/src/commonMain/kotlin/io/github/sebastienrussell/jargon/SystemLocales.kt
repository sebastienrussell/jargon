package io.github.sebastienrussell.jargon

import kotlin.concurrent.Volatile

/** The ordered Locale preferences of the system, as raw tags. */
internal object SystemLocales {
    /** Where the raw preference tags come from: the platform, unless a test injects its own. */
    @Volatile
    var tagSource: () -> List<String> = ::platformPreferredLocaleTags

    /** Restores the platform as [tagSource], after a test injected its own. */
    fun restorePlatformTagSource() {
        tagSource = ::platformPreferredLocaleTags
    }

    /**
     * The system preferences that can be read as a Locale, in order.
     * Read on every call, so that changes of the system Locale preferences apply immediately.
     */
    fun preferred(): List<LocaleTag> = tagSource().mapNotNull(::readSystemTag)

    private val subtagSeparator = Regex("[-_]")
    private val language = Regex("[a-zA-Z]{2,3}")
    private val region = Regex("[a-zA-Z]{2}|[0-9]{3}")

    /**
     * Reads the language and region of a tag reported by the system, which may also carry a script
     * or extensions (`zh-Hans-CN`, `en-US-u-mu-celsius`) or use underscores (`fr_CA`).
     */
    private fun readSystemTag(tag: String): LocaleTag? {
        val subtags = tag.split(subtagSeparator)
        val languageSubtag = subtags.first().takeIf { language.matches(it) && it.lowercase() != "und" } ?: return null
        val regionSubtag = subtags.drop(1)
            .takeWhile { it.length > 1 } // A single-character subtag introduces an extension.
            .firstOrNull { region.matches(it) }
        return LocaleTag.parseOrNull(if (regionSubtag == null) languageSubtag else "$languageSubtag-$regionSubtag")
    }
}

/** The ordered Locale preferences of the platform, as raw tags. */
internal expect fun platformPreferredLocaleTags(): List<String>
