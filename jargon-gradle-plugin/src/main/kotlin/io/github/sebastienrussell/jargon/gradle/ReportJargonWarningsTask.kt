package io.github.sebastienrussell.jargon.gradle

import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/**
 * Shows the warnings of the last generation on every build, so that missing Translations stay visible even
 * when the generation is up to date: in full when they changed since they were last shown, as a one-line
 * summary otherwise.
 */
@DisableCachingByDefault(because = "Only logs, and must run on every build")
public abstract class ReportJargonWarningsTask : DefaultTask() {

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    public abstract val warningsReport: RegularFileProperty

    /** The warnings as last shown, to tell new warnings from known ones. */
    @get:Internal
    public abstract val shownWarnings: RegularFileProperty

    init {
        outputs.upToDateWhen { false }
    }

    @TaskAction
    public fun report() {
        val report = warningsReport.get().asFile
        val warnings = report.readLines().filter { it.isNotBlank() }
        val shown = shownWarnings.get().asFile
        val known = shown.isFile && shown.readLines().filter { it.isNotBlank() } == warnings

        if (warnings.isNotEmpty()) {
            if (known) {
                logger.warn("Jargon: ${warnings.size} warning(s) in the Translation file, unchanged; see ${report.path}")
            } else {
                warnings.forEach { logger.warn("Jargon warning: $it") }
            }
        }
        shown.parentFile.mkdirs()
        shown.writeText(warnings.joinToString("\n"))
    }
}
