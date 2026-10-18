package io.github.sebastienrussell.jargon.gradle

/** The naming rule shared by Key segments and Placeholders, so that each one is a valid Kotlin identifier (ADR-0003). */
internal object Identifiers {
    val PATTERN = Regex("[a-z][a-zA-Z0-9]*")

    /** A Key: identifiers separated by `.`, each one a Group but the last. */
    val KEY_PATTERN = Regex("${PATTERN.pattern}(\\.${PATTERN.pattern})*")

    /** Kotlin hard keywords, which cannot be used as identifiers without backticks. */
    val KOTLIN_KEYWORDS = setOf(
        "as", "break", "class", "continue", "do", "else", "false", "for", "fun", "if", "in", "interface", "is",
        "null", "object", "package", "return", "super", "this", "throw", "true", "try", "typealias", "typeof",
        "val", "var", "when", "while",
    )

    fun isValid(name: String): Boolean = PATTERN.matches(name) && name !in KOTLIN_KEYWORDS
}
