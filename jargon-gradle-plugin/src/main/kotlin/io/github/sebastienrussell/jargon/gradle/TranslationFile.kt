package io.github.sebastienrussell.jargon.gradle

/** The content of a Translation file: each Key with its Translations by Locale tag, in file order. */
internal class TranslationFile(val keys: List<KeyEntry>) {

    class KeyEntry(val key: String, val translations: Map<String, String>)

    companion object {
        fun parse(json: String): TranslationFile {
            val root = Json.parse(json) as Json.Object
            return TranslationFile(
                root.members.map { (key, value) ->
                    KeyEntry(key, (value as Json.Object).members.mapValues { (it.value as Json.Text).value })
                },
            )
        }
    }
}
