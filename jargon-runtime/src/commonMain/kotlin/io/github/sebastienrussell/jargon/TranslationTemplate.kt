package io.github.sebastienrussell.jargon

/**
 * A Translation read through its syntax: `{name}` is a Placeholder, `{{` and `}}` are literal braces.
 *
 * The plugin reads every Translation with it at build time and refuses any [problems]; the runtime reads
 * them with it again to substitute the Placeholders, so both always agree on the syntax.
 */
@JargonGeneratedApi
public class TranslationTemplate private constructor(
    private val segments: List<Segment>,
    /** Placeholder names in order of first appearance, without repetition. */
    public val placeholders: List<String>,
    /** Why the Translation is malformed, if it is: each problem names the faulty brace. */
    public val problems: List<String>,
) {
    private sealed interface Segment {
        class Literal(val text: String) : Segment
        class Placeholder(val name: String) : Segment
    }

    /**
     * Replaces each Placeholder by its value in [values]. Values are inserted as is: a brace inside a value
     * is never read as a Placeholder. A Placeholder without value and a malformed brace are kept literally,
     * so a malformed Translation can never make an Accessor throw.
     */
    public fun format(values: Map<String, String>): String = buildString {
        for (segment in segments) {
            when (segment) {
                is Segment.Literal -> append(segment.text)
                is Segment.Placeholder -> append(values[segment.name] ?: "{${segment.name}}")
            }
        }
    }

    public companion object {
        public fun parse(translation: String): TranslationTemplate {
            val segments = mutableListOf<Segment>()
            val placeholders = LinkedHashSet<String>()
            val problems = mutableListOf<String>()
            val literal = StringBuilder()
            fun flushLiteral() {
                if (literal.isNotEmpty()) segments += Segment.Literal(literal.toString())
                literal.clear()
            }

            var index = 0
            while (index < translation.length) {
                val char = translation[index]
                val next = translation.getOrNull(index + 1)
                when {
                    char == '{' && next == '{' || char == '}' && next == '}' -> {
                        literal.append(char)
                        index += 2
                    }
                    char == '}' -> {
                        problems += "lone '}' at index $index; write '}}' for a literal brace"
                        literal.append(char)
                        index++
                    }
                    char == '{' -> {
                        val end = translation.indexOf('}', startIndex = index + 1)
                        if (end == -1) {
                            problems += "'{' at index $index is never closed; write '{{' for a literal brace"
                            literal.append(translation, index, translation.length)
                            index = translation.length
                        } else {
                            val name = translation.substring(index + 1, end)
                            flushLiteral()
                            segments += Segment.Placeholder(name)
                            placeholders += name
                            index = end + 1
                        }
                    }
                    else -> {
                        literal.append(char)
                        index++
                    }
                }
            }
            flushLiteral()
            return TranslationTemplate(segments, placeholders.toList(), problems)
        }
    }
}
