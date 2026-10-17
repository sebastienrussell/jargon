package io.github.sebastienrussell.jargon.gradle

/** A problem found in the Translation file, naming the Key, the Locale and the rule at fault. */
internal class Problem(val severity: Severity, val message: String) {
    enum class Severity { ERROR, WARNING }
}

/** Checks a Translation file before any code is generated, reporting every problem at once. */
internal class TranslationFileValidator(private val defaultLocale: String) {

    fun validate(file: TranslationFile): List<Problem> = file.keys.flatMap(::validateKey) + validateGroups(file)

    /** A name cannot be both a Key and a Group: `onboarding` and `onboarding.title`. */
    private fun validateGroups(file: TranslationFile): List<Problem> {
        val keys = file.keys.map { it.key }.toSet()
        return file.keys.flatMap { entry ->
            val segments = entry.key.split('.')
            (1 until segments.size)
                .map { segments.take(it).joinToString(".") }
                .filter { it in keys }
                .map { group ->
                    error(
                        "Key '$group' and Key '${entry.key}': '$group' cannot be both a Key and a Group; " +
                            "rename one of them",
                    )
                }
        }
    }

    private fun validateKey(entry: TranslationFile.KeyEntry): List<Problem> {
        val problems = mutableListOf<Problem>()
        val placeholdersByLocale = entry.translations.mapValues { (_, translation) -> Placeholders.of(translation) }
        for ((locale, placeholders) in placeholdersByLocale) {
            placeholders.problems.forEach { problems += error("Key '${entry.key}', Locale '$locale': $it") }
        }

        val reference = placeholdersByLocale[defaultLocale] ?: placeholdersByLocale.values.firstOrNull()
        val referenceLocale = if (defaultLocale in placeholdersByLocale) defaultLocale else placeholdersByLocale.keys.firstOrNull()
        if (reference != null) {
            for ((locale, placeholders) in placeholdersByLocale) {
                if (placeholders.names.toSet() != reference.names.toSet()) {
                    problems += error(
                        "Key '${entry.key}': every Translation of a Key must use the same Placeholders, but " +
                            "Locale '$referenceLocale' uses ${reference.names.describe()} and " +
                            "Locale '$locale' uses ${placeholders.names.describe()}",
                    )
                }
            }
        }
        return problems
    }

    private fun List<String>.describe() = if (isEmpty()) "none" else joinToString(", ") { "{$it}" }

    private fun error(message: String) = Problem(Problem.Severity.ERROR, message)
}
