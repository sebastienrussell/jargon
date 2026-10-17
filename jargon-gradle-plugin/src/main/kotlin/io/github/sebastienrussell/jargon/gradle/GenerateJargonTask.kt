package io.github.sebastienrussell.jargon.gradle

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File

/** Validates the Translation file and generates the Accessors, with the Translations embedded (ADR-0002). */
@CacheableTask
public abstract class GenerateJargonTask : DefaultTask() {

    // Not @InputFile, so that a missing Translation file gets Jargon's own message rather than Gradle's.
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    public abstract val translationFile: RegularFileProperty

    // Optional for Gradle, so that a missing option gets a message that says what to add.
    @get:Input
    @get:Optional
    public abstract val packageName: Property<String>

    @get:Input
    @get:Optional
    public abstract val defaultLocale: Property<String>

    @get:Input
    public abstract val objectName: Property<String>

    @get:Input
    public abstract val visibility: Property<String>

    @get:Input
    public abstract val strict: Property<Boolean>

    @get:OutputDirectory
    public abstract val outputDirectory: DirectoryProperty

    @TaskAction
    public fun generate() {
        val file = translationFile.get().asFile
        if (!file.isFile) {
            throw GradleException(
                "Jargon: Translation file not found at ${file.path}. Create it, or point to it with " +
                    "jargon { translationFile = file(\"path/to/translations.json\") }",
            )
        }

        val packageName = packageName.orNull
        val defaultLocale = defaultLocale.orNull
        val canonicalDefaultLocale = defaultLocale?.let(LocaleTags::normalize)
        val reading = TranslationFile.read(file.readText())
        report(
            file,
            validateConfiguration(packageName, defaultLocale, objectName.get(), visibility.get()) + reading.problems +
                TranslationFileValidator(canonicalDefaultLocale, strict.get()).validate(reading.file),
        )

        val source = AccessorGenerator(
            packageName = packageName!!,
            objectName = objectName.get(),
            visibility = visibility.get(),
            defaultLocale = canonicalDefaultLocale!!,
        ).generate(reading.file.withCanonicalLocales())

        val directory = outputDirectory.get().asFile
        directory.deleteRecursively()
        directory.resolve(packageName.replace('.', '/')).apply { mkdirs() }
            .resolve("${objectName.get()}.kt").writeText(source)
    }

    private fun validateConfiguration(
        packageName: String?,
        defaultLocale: String?,
        objectName: String,
        visibility: String,
    ): List<Problem> = buildList {
        when {
            packageName == null -> add(
                error("'packageName' is not set; add the package of the generated code: jargon { packageName = \"com.example.app\" }"),
            )
            !PACKAGE_PATTERN.matches(packageName) || packageName.split('.').any { it in Identifiers.KOTLIN_KEYWORDS } ->
                add(error("packageName '$packageName' is not a valid Kotlin package name"))
        }
        when {
            defaultLocale == null -> add(
                error("'defaultLocale' is not set; add the Default locale as a BCP 47 tag: jargon { defaultLocale = \"en\" }"),
            )
            LocaleTags.normalize(defaultLocale) == null ->
                add(error("defaultLocale '$defaultLocale' is not a valid Locale tag; ${LocaleTags.EXPECTED}"))
        }
        // PascalCase, so that the object can never collide with a Key, which is in lowerCamelCase.
        if (!OBJECT_NAME_PATTERN.matches(objectName)) {
            add(error("objectName '$objectName' is not a valid object name; expected PascalCase, like \"Jargon\" or \"Strings\""))
        }
        if (visibility !in VISIBILITIES) {
            add(error("visibility '$visibility' is not supported; expected 'public' or 'internal'"))
        }
    }

    /** Logs every warning, then fails with every error at once. */
    private fun report(file: File, problems: List<Problem>) {
        val (errors, warnings) = problems.partition { it.severity == Problem.Severity.ERROR }
        warnings.forEach { logger.warn("Jargon warning in ${file.name}: ${it.message}") }
        if (errors.isNotEmpty()) {
            throw GradleException(
                buildString {
                    append("Jargon found ${errors.size} error(s) in ${file.path}:")
                    errors.forEach { append("\n  - ").append(it.message) }
                },
            )
        }
    }

    private fun error(message: String) = Problem(Problem.Severity.ERROR, message)

    private companion object {
        val OBJECT_NAME_PATTERN = Regex("[A-Z][a-zA-Z0-9]*")
        val VISIBILITIES = setOf("public", "internal")
        val PACKAGE_PATTERN = Regex("[a-zA-Z_][a-zA-Z0-9_]*(\\.[a-zA-Z_][a-zA-Z0-9_]*)*")
    }
}
