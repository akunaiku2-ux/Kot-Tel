package app.tgcloud.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidComposeLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply("app.tgcloud.android.library")
        target.pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        target.extensions.configure<LibraryExtension> {
            buildFeatures.compose = true
        }
    }
}
