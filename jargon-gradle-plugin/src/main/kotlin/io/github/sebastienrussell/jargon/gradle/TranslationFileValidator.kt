package io.github.sebastienrussell.jargon.gradle

/** A problem found in the configuration or the Translation file, naming the Key, the Locale and the rule at fault. */
internal class Problem(val severity: Severity, val message: String) {
    enum class Severity { ERROR, WARNING }
}

/**
 * Checks a Translation file before any code is generated, reporting every problem at once.
 *
 * @param defaultLocale the canonical Default locale, or `null` if it is not configured correctly, in which
 * case the checks that depend on it are skipped.
 * @param strict whether a missing Translation for a Supported locale other than the Default locale is an error.
 */
internal class TranslationFileValidator(private val defaultLocale: String?, private val strict: Boolean) {

    fun validate(file: TranslationFile): List<Problem> {
        val supportedLocales = file.keys
            .flatMap { entry -> entry.translations.keys.mapNotNull(LocaleTags::normalize) }
            .toSortedSet()
        return file.keys.flatMap { validateKey(it, supportedLocales) } + validateGroups(file) +
            validateDefaultLocaleIsSupported(file, supportedLocales)
    }

    private fun validateKey(entry: TranslationFile.KeyEntry, supportedLocales: Set<String>): List<Problem> {
        val key = entry.key
        val problems = mutableListOf<Problem>()

        if (!KEY_PATTERN.matches(key)) {
            problems += error("Key '$key': a Key must be in lowerCamelCase, with Groups separated by '.' (${KEY_PATTERN.pattern})")
        } else {
            key.split('.').filter { it in Identifiers.KOTLIN_KEYWORDS }.forEach {
                problems += error("Key '$key': '$it' is a Kotlin keyword and cannot be a Key or Group name")
            }
        }

        // Canonical Locale -> the tag as written, for the Locales that are valid and not repeated.
        val locales = linkedMapOf<String, String>()
        for (tag in entry.translations.keys) {
            val locale = LocaleTags.normalize(tag)
            when {
                locale == null -> problems += error("Key '$key', Locale '$tag': invalid Locale tag; ${LocaleTags.EXPECTED}")
                locale in locales -> problems += error(
                    "Key '$key', Locale '$tag': same Locale as '${locales.getValue(locale)}'; keep only one Translation",
                )
                else -> locales[locale] = tag
            }
        }

        val placeholders = locales.mapValues { (_, tag) -> Placeholders.of(entry.translations.getValue(tag)) }
        for ((locale, translationPlaceholders) in placeholders) {
            translationPlaceholders.problems.forEach { problems += error("Key '$key', Locale '${locales[locale]}': $it") }
        }
        val referenceLocale = defaultLocale?.takeIf { it in placeholders } ?: placeholders.keys.firstOrNull()
        if (referenceLocale != null) {
            val reference = placeholders.getValue(referenceLocale).names.toSet()
            for ((locale, translationPlaceholders) in placeholders) {
                if (translationPlaceholders.names.toSet() != reference) {
                    problems += error(
                        "Key '$key': every Translation of a Key must use the same Placeholders, but " +
                            "Locale '${locales[referenceLocale]}' uses ${reference.describe()} and " +
                            "Locale '${locales[locale]}' uses ${translationPlaceholders.names.describe()}",
                    )
                }
            }
        }

        if (defaultLocale != null) {
            if (defaultLocale !in locales) {
                problems += error("Key '$key', Locale '$defaultLocale': missing Translation for the Default locale; every Key needs one")
            }
            for (locale in supportedLocales - locales.keys - defaultLocale) {
                problems += if (strict) {
                    error("Key '$key', Locale '$locale': missing Translation (an error because strict = true)")
                } else {
                    warning("Key '$key', Locale '$locale': missing Translation; the Fallback chain applies (an error with strict = true)")
                }
            }
        }
        return problems
    }

    /** A name cannot be both a Key and a Group: `onboarding` and `onboarding.title`. */
    private fun validateGroups(file: TranslationFile): List<Problem> {
        val keys = file.keys.map { it.key }.toSet()
        return file.keys.flatMap { entry ->
            val segments = entry.key.split('.')
            (1 until segments.size)
                .map { segments.take(it).joinToString(".") }
                .filter { it in keys }
                .map { group ->
                    error("Key '$group' and Key '${entry.key}': '$group' cannot be both a Key and a Group; rename one of them")
                }
        }
    }

    /** Without any Key, no Locale is supported, not even the Default locale. */
    private fun validateDefaultLocaleIsSupported(file: TranslationFile, supportedLocales: Set<String>): List<Problem> =
        if (defaultLocale != null && file.keys.isEmpty() && defaultLocale !in supportedLocales) {
            listOf(error("Locale '$defaultLocale': the Default locale has no Translation; add at least one Key"))
        } else {
            emptyList()
        }

    private fun Collection<String>.describe() = if (isEmpty()) "none" else joinToString(", ") { "{$it}" }

    private fun error(message: String) = Problem(Problem.Severity.ERROR, message)

    private fun warning(message: String) = Problem(Problem.Severity.WARNING, message)

    private companion object {
        val KEY_PATTERN = Regex("[a-z][a-zA-Z0-9]*(\\.[a-z][a-zA-Z0-9]*)*")
    }
}
