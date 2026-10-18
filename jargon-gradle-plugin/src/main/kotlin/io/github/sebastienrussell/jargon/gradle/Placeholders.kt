package io.github.sebastienrussell.jargon.gradle

import io.github.sebastienrussell.jargon.TranslationTemplate

/**
 * The Placeholders of a Translation, read with the runtime's own syntax, plus the build-time rule that each
 * name must become a valid parameter of the generated function.
 */
internal class Placeholders private constructor(
    /** Placeholder names in order of first appearance, without repetition. */
    val names: List<String>,
    /** Why the Translation is malformed, if it is. */
    val problems: List<String>,
) {
    companion object {
        /** Reserved for the explicit Locale parameter of every Accessor. */
        const val RESERVED_NAME = "locale"

        fun of(translation: String): Placeholders {
            val template = TranslationTemplate.parse(translation)
            val invalidNames = template.placeholders.filterNot { Identifiers.isValid(it) && it != RESERVED_NAME }
            return Placeholders(
                names = template.placeholders - invalidNames.toSet(),
                problems = template.problems + invalidNames.map {
                    "invalid Placeholder name '$it'; a Placeholder name is in lowerCamelCase " +
                        "(${Identifiers.PATTERN.pattern}), is not a Kotlin keyword and is not '$RESERVED_NAME'"
                },
            )
        }
    }
}
