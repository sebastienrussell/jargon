package io.github.sebastienrussell.jargon.gradle

import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property

/** The `jargon { … }` block. */
public abstract class JargonExtension {
    /** Package of the generated code. Required. */
    public abstract val packageName: Property<String>

    /** Default locale, as a BCP 47 tag (`en`, `fr-CA`). Required. */
    public abstract val defaultLocale: Property<String>

    /** Name of the generated object. Defaults to `Jargon`. */
    public abstract val objectName: Property<String>

    /** Visibility of the generated code: `public` (the default) or `internal`. */
    public abstract val visibility: Property<String>

    /** Translation file. Defaults to `src/commonMain/translations.json`. */
    public abstract val translationFile: RegularFileProperty

    /**
     * Whether a missing Translation for a Supported locale other than the Default locale fails the build,
     * rather than being a warning. Defaults to `false`.
     */
    public abstract val strict: Property<Boolean>
}
