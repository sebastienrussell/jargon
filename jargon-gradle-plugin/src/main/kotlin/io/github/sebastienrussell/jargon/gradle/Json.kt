package io.github.sebastienrussell.jargon.gradle

/**
 * A minimal JSON reader that keeps repeated member names, which JSON allows, so that a Key or a Locale
 * declared twice is reported by name instead of being silently overwritten.
 */
internal sealed interface Json {
    /** Members in file order, repeated names included: JSON allows them, and the caller decides. */
    class Object(val members: List<Pair<String, Json>>) : Json
    class Array(val elements: List<Json>) : Json
    class Text(val value: String) : Json
    class Number(val literal: String) : Json
    class Bool(val value: Boolean) : Json
    data object Null : Json

    class SyntaxException(message: String) : Exception(message)

    companion object {
        fun parse(text: String): Json = Reader(text).readDocument()
    }

    private class Reader(private val text: String) {
        private var index = 0

        fun readDocument(): Json {
            skipWhitespace()
            val value = readValue()
            skipWhitespace()
            if (index < text.length) fail("unexpected '${text[index]}' after the end of the document")
            return value
        }

        private fun readValue(): Json {
            if (index >= text.length) fail("unexpected end of file")
            return when (val char = text[index]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> Text(readString())
                't' -> readLiteral("true", Bool(true))
                'f' -> readLiteral("false", Bool(false))
                'n' -> readLiteral("null", Null)
                else -> if (char == '-' || char.isDigit()) readNumber() else fail("unexpected '$char'")
            }
        }

        private fun readObject(): Object {
            index++ // {
            val members = mutableListOf<Pair<String, Json>>()
            skipWhitespace()
            if (peek() == '}') {
                index++
                return Object(members)
            }
            while (true) {
                skipWhitespace()
                if (peek() != '"') fail("expected a member name in double quotes")
                val name = readString()
                skipWhitespace()
                expect(':')
                skipWhitespace()
                members += name to readValue()
                skipWhitespace()
                when (peek()) {
                    ',' -> index++
                    '}' -> {
                        index++
                        return Object(members)
                    }
                    else -> fail("expected ',' or '}'")
                }
            }
        }

        private fun readArray(): Array {
            index++ // [
            val elements = mutableListOf<Json>()
            skipWhitespace()
            if (peek() == ']') {
                index++
                return Array(elements)
            }
            while (true) {
                skipWhitespace()
                elements += readValue()
                skipWhitespace()
                when (peek()) {
                    ',' -> index++
                    ']' -> {
                        index++
                        return Array(elements)
                    }
                    else -> fail("expected ',' or ']'")
                }
            }
        }

        private fun readString(): String {
            index++ // opening quote
            val builder = StringBuilder()
            while (true) {
                if (index >= text.length) fail("unterminated string")
                when (val char = text[index++]) {
                    '"' -> return builder.toString()
                    '\\' -> {
                        if (index >= text.length) fail("unterminated string")
                        when (val escaped = text[index++]) {
                            '"', '\\', '/' -> builder.append(escaped)
                            'b' -> builder.append('\b')
                            'f' -> builder.append('\u000C')
                            'n' -> builder.append('\n')
                            'r' -> builder.append('\r')
                            't' -> builder.append('\t')
                            'u' -> {
                                val hex = text.substring(index, minOf(index + 4, text.length))
                                val code = hex.takeIf { it.length == 4 }?.toIntOrNull(16)
                                    ?: fail("invalid unicode escape '\\u$hex'")
                                builder.append(code.toChar())
                                index += 4
                            }
                            else -> fail("invalid escape '\\$escaped'")
                        }
                    }
                    else -> if (char < ' ') fail("unescaped control character in string") else builder.append(char)
                }
            }
        }

        private fun readNumber(): Number {
            val start = index
            while (index < text.length && (text[index].isDigit() || text[index] in "+-.eE")) index++
            val literal = text.substring(start, index)
            if (literal.toDoubleOrNull() == null) fail("invalid number '$literal'")
            return Number(literal)
        }

        private fun readLiteral(literal: String, value: Json): Json {
            if (!text.startsWith(literal, index)) fail("unexpected '${text[index]}'")
            index += literal.length
            return value
        }

        private fun peek(): Char? = text.getOrNull(index)

        private fun expect(char: Char) {
            if (peek() != char) fail("expected '$char'")
            index++
        }

        private fun skipWhitespace() {
            while (index < text.length && text[index] in " \t\r\n") index++
        }

        private fun fail(reason: String): Nothing {
            val before = text.substring(0, minOf(index, text.length))
            val line = before.count { it == '\n' } + 1
            val column = index - (before.lastIndexOf('\n') + 1) + 1
            throw SyntaxException("$reason (line $line, column $column)")
        }
    }
}
