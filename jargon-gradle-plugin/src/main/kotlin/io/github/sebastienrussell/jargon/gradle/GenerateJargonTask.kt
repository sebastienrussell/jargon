package io.github.sebastienrussell.jargon.gradle

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File

/** Reads the Translation file and generates the Accessors, with the Translations embedded (ADR-0002). */
@CacheableTask
public abstract class GenerateJargonTask : DefaultTask() {

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    public abstract val translationFile: RegularFileProperty

    @get:Input
    public abstract val packageName: Property<String>

    @get:Input
    public abstract val defaultLocale: Property<String>

    @get:OutputDirectory
    public abstract val outputDirectory: DirectoryProperty

    @TaskAction
    public fun generate() {
        val file = translationFile.get().asFile
        val reading = TranslationFile.read(file.readText())
        val translations = reading.file
        report(file, reading.problems + TranslationFileValidator(defaultLocale.get()).validate(translations))

        val source = AccessorGenerator(
            packageName = packageName.get(),
            objectName = "Jargon",
            defaultLocale = defaultLocale.get(),
        ).generate(translations)

        val directory = outputDirectory.get().asFile
        directory.deleteRecursively()
        directory.resolve(packageName.get().replace('.', '/')).apply { mkdirs() }
            .resolve("Jargon.kt").writeText(source)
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
}
