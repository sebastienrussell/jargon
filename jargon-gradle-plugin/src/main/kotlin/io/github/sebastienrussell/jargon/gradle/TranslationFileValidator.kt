package io.github.sebastienrussell.jargon.gradle

/**
 * Checks a Translation file before any code is generated, reporting every problem at once.
 *
 * @param defaultLocale the canonical Default locale, or `null` if it is not configured correctly, in which
 * case the checks that depend on it are skipped.
 * @param strict whether a missing Translation for a Supported locale other than the Default locale is an error.
 */
internal class TranslationFileValidator(private val defaultLocale: String?, private val strict: Boolean) {

    fun validate(file: TranslationFile): List<Problem> =
        file.keys.flatMap { validateKey(it, file.supportedLocales) } +
            checkKeysAreNotGroups(file) +
            checkDefaultLocaleIsSupported(file)

    private fun validateKey(entry: TranslationFile.KeyEntry, supportedLocales: Set<String>): List<Problem> {
        val (locales, localeProblems) = readLocales(entry)
        return checkKeyName(entry.key) + localeProblems + checkPlaceholders(entry, locales) +
            checkMissingTranslations(entry.key, locales.keys, supportedLocales)
    }

    private fun checkKeyName(key: String): List<Problem> =
        if (!Identifiers.KEY_PATTERN.matches(key)) {
            listOf(Problem.error("Key '$key': a Key must be in lowerCamelCase, with Groups separated by '.' (${Identifiers.KEY_PATTERN.pattern})"))
        } else {
            key.split('.').filter { it in Identifiers.KOTLIN_KEYWORDS }.map {
                Problem.error("Key '$key': '$it' is a Kotlin keyword and cannot be a Key or Group name")
            }
        }

    /** The valid Locales of a Key, in canonical form, each mapped to the tag as written in the file. */
    private fun readLocales(entry: TranslationFile.KeyEntry): Pair<Map<String, String>, List<Problem>> {
        val locales = linkedMapOf<String, String>()
        val problems = mutableListOf<Problem>()
        for (writtenTag in entry.translations.keys) {
            val locale = LocaleTags.normalize(writtenTag)
            when {
                locale == null -> problems += Problem.error(
                    "Key '${entry.key}', Locale '$writtenTag': invalid Locale tag; ${LocaleTags.EXPECTED}",
                )
                locale in locales -> problems += Problem.error(
                    "Key '${entry.key}', Locale '$writtenTag': same Locale as '${locales.getValue(locale)}'; keep only one Translation",
                )
                else -> locales[locale] = writtenTag
            }
        }
        return locales to problems
    }

    /** Each Translation is well formed, and every Translation of the Key uses the same Placeholders. */
    private fun checkPlaceholders(entry: TranslationFile.KeyEntry, locales: Map<String, String>): List<Problem> {
        val placeholders = locales.mapValues { (_, writtenTag) -> Placeholders.of(entry.translations.getValue(writtenTag)) }
        val malformed = placeholders.flatMap { (locale, translationPlaceholders) ->
            translationPlaceholders.problems.map { Problem.error("Key '${entry.key}', Locale '${locales[locale]}': $it") }
        }

        val referenceLocale = defaultLocale?.takeIf { it in placeholders } ?: placeholders.keys.firstOrNull()
            ?: return malformed
        val reference = placeholders.getValue(referenceLocale).names.toSet()
        val inconsistent = placeholders
            .filterValues { it.names.toSet() != reference }
            .map { (locale, translationPlaceholders) ->
                Problem.error(
                    "Key '${entry.key}': every Translation of a Key must use the same Placeholders, but " +
                        "Locale '${locales[referenceLocale]}' uses ${reference.describe()} and " +
                        "Locale '${locales[locale]}' uses ${translationPlaceholders.names.describe()}",
                )
            }
        return malformed + inconsistent
    }

    /** An error for the Default locale; a warning, or an error in strict mode, for another Supported locale. */
    private fun checkMissingTranslations(key: String, locales: Set<String>, supportedLocales: Set<String>): List<Problem> {
        if (defaultLocale == null) return emptyList()
        val missingDefault = if (defaultLocale in locales) {
            emptyList()
        } else {
            listOf(Problem.error("Key '$key', Locale '$defaultLocale': missing Translation for the Default locale; every Key needs one"))
        }
        val missingOthers = (supportedLocales - locales - defaultLocale).map { locale ->
            if (strict) {
                Problem.error("Key '$key', Locale '$locale': missing Translation (an error because strict = true)")
            } else {
                Problem.warning("Key '$key', Locale '$locale': missing Translation; the Fallback chain applies (an error with strict = true)")
            }
        }
        return missingDefault + missingOthers
    }

    /** A name cannot be both a Key and a Group: `onboarding` and `onboarding.title`. */
    private fun checkKeysAreNotGroups(file: TranslationFile): List<Problem> {
        val keys = file.keys.map { it.key }.toSet()
        return file.keys.flatMap { entry ->
            val segments = entry.key.split('.')
            (1 until segments.size)
                .map { segments.take(it).joinToString(".") }
                .filter { it in keys }
                .map { group ->
                    Problem.error("Key '$group' and Key '${entry.key}': '$group' cannot be both a Key and a Group; rename one of them")
                }
        }
    }

    /** Without any Key, no Locale is supported, not even the Default locale; otherwise each Key reports it. */
    private fun checkDefaultLocaleIsSupported(file: TranslationFile): List<Problem> =
        if (defaultLocale != null && file.keys.isEmpty()) {
            listOf(Problem.error("Locale '$defaultLocale': the Default locale has no Translation; add at least one Key"))
        } else {
            emptyList()
        }

    private fun Collection<String>.describe() = if (isEmpty()) "none" else joinToString(", ") { "{$it}" }
}
