package io.github.sebastienrussell.jargon.gradle

/** The options of the `jargon { … }` block, once checked. */
internal class Configuration(
    val packageName: String,
    val objectName: String,
    val visibility: String,
    /** In canonical form (`fr-CA`). */
    val defaultLocale: String,
    val strict: Boolean,
) {
    /**
     * The outcome of checking the options: the [configuration] when every option is valid, and the canonical
     * [defaultLocale] on its own, so that the Translation file can still be checked against it otherwise.
     */
    class Checked(val configuration: Configuration?, val defaultLocale: String?, val problems: List<Problem>)

    companion object {
        private val OBJECT_NAME_PATTERN = Regex("[A-Z][a-zA-Z0-9]*")
        private val VISIBILITIES = setOf("public", "internal")
        private val PACKAGE_PATTERN = Regex("[a-zA-Z_][a-zA-Z0-9_]*(\\.[a-zA-Z_][a-zA-Z0-9_]*)*")

        fun check(
            packageName: String?,
            defaultLocale: String?,
            objectName: String,
            visibility: String,
            strict: Boolean,
        ): Checked {
            val problems = mutableListOf<Problem>()
            when {
                packageName == null -> problems += Problem.error(
                    "'packageName' is not set; add the package of the generated code: jargon { packageName = \"com.example.app\" }",
                )
                !PACKAGE_PATTERN.matches(packageName) || packageName.split('.').any { it in Identifiers.KOTLIN_KEYWORDS } ->
                    problems += Problem.error("packageName '$packageName' is not a valid Kotlin package name")
            }
            val canonicalDefaultLocale = defaultLocale?.let(LocaleTags::normalize)
            when {
                defaultLocale == null -> problems += Problem.error(
                    "'defaultLocale' is not set; add the Default locale as a BCP 47 tag: jargon { defaultLocale = \"en\" }",
                )
                canonicalDefaultLocale == null ->
                    problems += Problem.error("defaultLocale '$defaultLocale' is not a valid Locale tag; ${LocaleTags.EXPECTED}")
            }
            // PascalCase, so that the object can never collide with a Key, which is in lowerCamelCase.
            if (!OBJECT_NAME_PATTERN.matches(objectName)) {
                problems += Problem.error(
                    "objectName '$objectName' is not a valid object name; expected PascalCase, like \"Jargon\" or \"Strings\"",
                )
            }
            if (visibility !in VISIBILITIES) {
                problems += Problem.error("visibility '$visibility' is not supported; expected 'public' or 'internal'")
            }

            val configuration = if (problems.isEmpty()) {
                Configuration(packageName!!, objectName, visibility, canonicalDefaultLocale!!, strict)
            } else {
                null
            }
            return Checked(configuration, canonicalDefaultLocale, problems)
        }
    }
}
