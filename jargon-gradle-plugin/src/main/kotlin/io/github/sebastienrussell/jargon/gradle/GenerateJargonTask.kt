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
import org.gradle.api.tasks.OutputFile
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

    /** The warnings of this generation, one per line, shown on every build by [ReportJargonWarningsTask]. */
    @get:OutputFile
    public abstract val warningsReport: RegularFileProperty

    @TaskAction
    public fun generate() {
        val file = translationFile.get().asFile
        val checked = Configuration.check(
            packageName = packageName.orNull,
            defaultLocale = defaultLocale.orNull,
            objectName = objectName.get(),
            visibility = visibility.get(),
            strict = strict.get(),
        )
        val parsed = if (file.isFile) {
            TranslationFile.parse(file.readText())
        } else {
            TranslationFile.missing(
                "Translation file not found at ${file.path}; create it, or point to it with " +
                    "jargon { translationFile = file(\"path/to/translations.json\") }",
            )
        }
        val keyProblems = if (parsed.readable) {
            TranslationFileValidator(checked.defaultLocale, strict.get()).validate(parsed.file)
        } else {
            emptyList()
        }
        report(file, checked.problems + parsed.problems + keyProblems)

        val configuration = checked.configuration!!
        val source = AccessorGenerator(configuration).generate(parsed.file.withCanonicalLocales())

        val directory = outputDirectory.get().asFile
        directory.deleteRecursively()
        directory.resolve(configuration.packageName.replace('.', '/')).apply { mkdirs() }
            .resolve("${configuration.objectName}.kt").writeText(source)
    }

    /** Records every warning for [ReportJargonWarningsTask], then fails with every error at once. */
    private fun report(file: File, problems: List<Problem>) {
        val (errors, warnings) = problems.partition { it.severity == Problem.Severity.ERROR }
        warningsReport.get().asFile.apply { parentFile.mkdirs() }.writeText(warnings.joinToString("\n") { it.message })
        if (errors.isNotEmpty()) {
            throw GradleException(
                buildString {
                    append("Jargon found ${errors.size} error(s) in ${file.path}:")
                    errors.forEach { append("\n  - ").append(it.message) }
                },
            )
        }
    }
}
