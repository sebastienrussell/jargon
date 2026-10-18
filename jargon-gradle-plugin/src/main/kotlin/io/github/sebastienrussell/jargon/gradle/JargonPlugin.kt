package io.github.sebastienrussell.jargon.gradle

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import java.util.Properties

public class JargonPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val extension = project.extensions.create("jargon", JargonExtension::class.java)
        extension.translationFile.convention(project.layout.projectDirectory.file(DEFAULT_TRANSLATION_FILE))
        extension.objectName.convention("Jargon")
        extension.visibility.convention("public")
        extension.strict.convention(false)

        val generate = project.tasks.register("generateJargon", GenerateJargonTask::class.java) {
            group = "jargon"
            description = "Generates the Jargon Accessors from the Translation file."
            translationFile.set(extension.translationFile)
            packageName.set(extension.packageName)
            defaultLocale.set(extension.defaultLocale)
            objectName.set(extension.objectName)
            visibility.set(extension.visibility)
            strict.set(extension.strict)
            outputDirectory.set(project.layout.buildDirectory.dir("generated/jargon/commonMain/kotlin"))
            warningsReport.set(project.layout.buildDirectory.file("jargon/jargon-warnings.txt"))
        }
        val reportWarnings = project.tasks.register("reportJargonWarnings", ReportJargonWarningsTask::class.java) {
            group = "jargon"
            description = "Shows the warnings of the last Jargon generation."
            warningsReport.set(generate.flatMap { it.warningsReport })
            shownWarnings.set(project.layout.buildDirectory.file("jargon/jargon-warnings-shown.txt"))
        }
        generate.configure { finalizedBy(reportWarnings) }

        project.plugins.withId("org.jetbrains.kotlin.multiplatform") {
            val kotlin = project.extensions.getByType(KotlinMultiplatformExtension::class.java)
            kotlin.sourceSets.named("commonMain") {
                this.kotlin.srcDir(generate.flatMap { it.outputDirectory })
                dependencies {
                    api("io.github.sebastienrussell:jargon-runtime:$pluginVersion")
                }
            }
            // The IDE runs this task on Gradle sync, so the Accessors exist for autocompletion before any build.
            project.tasks.named { it == "prepareKotlinIdeaImport" }.configureEach { dependsOn(generate) }
        }
    }

    private companion object {
        const val DEFAULT_TRANSLATION_FILE = "src/commonMain/translations.json"

        val pluginVersion: String by lazy {
            Properties().apply {
                JargonPlugin::class.java.getResourceAsStream("/jargon-plugin.properties")!!.use { load(it) }
            }.getProperty("version")
        }
    }
}
