package io.github.sebastienrussell.jargon.gradle

/** A problem found in the configuration or the Translation file, naming the Key, the Locale and the rule at fault. */
internal class Problem private constructor(val severity: Severity, val message: String) {
    enum class Severity { ERROR, WARNING }

    companion object {
        fun error(message: String) = Problem(Severity.ERROR, message)

        fun warning(message: String) = Problem(Severity.WARNING, message)
    }
}
