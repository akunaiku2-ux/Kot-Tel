package app.tgcloud.buildlogic

import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

internal fun Project.configureHiltAndKsp() {
    pluginManager.apply("com.google.devtools.ksp")
    pluginManager.apply("com.google.dagger.hilt.android")
    val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")
    dependencies.add("implementation", catalog.findLibrary("hilt-android").get())
    dependencies.add("ksp", catalog.findLibrary("hilt-compiler").get())
}
