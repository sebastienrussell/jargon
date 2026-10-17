plugins {
    `kotlin-dsl`
}

group = "io.github.sebastienrussell"
version = libs.versions.jargon.get()

dependencies {
    compileOnly(libs.kotlin.gradle.plugin)
}

gradlePlugin {
    plugins {
        create("jargon") {
            id = "io.github.sebastienrussell.jargon"
            implementationClass = "io.github.sebastienrussell.jargon.gradle.JargonPlugin"
        }
    }
}
