package io.github.sebastienrussell.jargon.gradle

/** The content of a Translation file: each Key with its Translations by Locale tag, in file order. */
internal class TranslationFile(val keys: List<KeyEntry>) {

    class KeyEntry(val key: String, val translations: Map<String, String>)

    /**
     * The Keys that have the expected shape, and the problems found in the others. A file that is missing or
     * not JSON at all is not [readable], so its Keys cannot be checked.
     */
    class Parsed(val file: TranslationFile, val problems: List<Problem>, val readable: Boolean = true)

    /** Every valid Locale that appears in the file, in canonical form and sorted. */
    val supportedLocales: Set<String> by lazy {
        keys.flatMap { entry -> entry.translations.keys.mapNotNull(LocaleTags::normalize) }.toSortedSet()
    }

    /** This file with every Locale tag in canonical form (`fr-CA` for `fr-ca`), once validated. */
    fun withCanonicalLocales(): TranslationFile = TranslationFile(
        keys.map { entry -> KeyEntry(entry.key, entry.translations.mapKeys { (tag, _) -> LocaleTags.normalize(tag)!! }) },
    )

    companion object {
        private const val SHAPE = "a JSON object mapping each Key to an object mapping each Locale to its Translation"

        fun parse(json: String): Parsed {
            val root = try {
                Json.parse(json)
            } catch (exception: Json.SyntaxException) {
                return failure("the Translation file is not valid JSON: ${exception.message}")
            }
            if (root !is Json.Object) {
                return failure("the Translation file must be $SHAPE, but its root is ${root.describe()}")
            }

            val problems = mutableListOf<Problem>()
            val keys = root.members.mapNotNull { (key, value) ->
                if (value !is Json.Object) {
                    problems += Problem.error(
                        "Key '$key': expected an object mapping each Locale to its Translation, found ${value.describe()}",
                    )
                    return@mapNotNull null
                }
                val translations = value.members.mapNotNull { (locale, translation) ->
                    if (translation is Json.Text) {
                        locale to translation.value
                    } else {
                        problems += Problem.error(
                            "Key '$key', Locale '$locale': expected the Translation as a string, found ${translation.describe()}",
                        )
                        null
                    }
                }
                KeyEntry(key, translations.toMap())
            }
            return Parsed(TranslationFile(keys), problems)
        }

        /** A Translation file that cannot be read, described by [message]. */
        fun missing(message: String): Parsed = failure(message)

        private fun failure(message: String) =
            Parsed(TranslationFile(emptyList()), listOf(Problem.error(message)), readable = false)

        private fun Json.describe(): String = when (this) {
            is Json.Object -> "an object"
            is Json.Array -> "an array"
            is Json.Text -> "a string"
            is Json.Number -> "a number"
            is Json.Bool -> "a boolean"
            Json.Null -> "null"
        }
    }
}
