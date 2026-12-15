package app.tgcloud.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.library")
            configureHiltAndKsp()
            extensions.configure<LibraryExtension> {
                namespace = "app.tgcloud." + target.path.removePrefix(":").replace(':', '.')
                compileSdk {
                    version = release(37) {
                        minorApiLevel = 1
                    }
                }
                defaultConfig {
                    minSdk = 26
                    ndk.abiFilters += "arm64-v8a"
                }
                testOptions.unitTests.isIncludeAndroidResources = true
                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }
            }
        }
    }
}
