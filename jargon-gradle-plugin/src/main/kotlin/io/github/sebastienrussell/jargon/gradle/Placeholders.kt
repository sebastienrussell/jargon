package io.github.sebastienrussell.jargon.gradle

/** The Placeholders of a Translation, read from its `{name}`, `{{` and `}}` syntax. */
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
            val names = LinkedHashSet<String>()
            val problems = mutableListOf<String>()
            var index = 0
            while (index < translation.length) {
                val char = translation[index]
                val next = translation.getOrNull(index + 1)
                when {
                    char == '{' && next == '{' || char == '}' && next == '}' -> index += 2
                    char == '}' -> {
                        problems += "lone '}' at index $index; write '}}' for a literal brace"
                        index++
                    }
                    char == '{' -> {
                        val end = translation.indexOf('}', startIndex = index + 1)
                        if (end == -1) {
                            problems += "'{' at index $index is never closed; write '{{' for a literal brace"
                            break
                        }
                        val name = translation.substring(index + 1, end)
                        if (Identifiers.isValid(name) && name != RESERVED_NAME) {
                            names += name
                        } else {
                            problems += "invalid Placeholder name '$name'; a Placeholder name is in lowerCamelCase " +
                                "(${Identifiers.PATTERN.pattern}), is not a Kotlin keyword and is not '$RESERVED_NAME'"
                        }
                        index = end + 1
                    }
                    else -> index++
                }
            }
            return Placeholders(names.toList(), problems)
        }
    }
}
