package app.tgcloud.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.library")
            configureHiltAndKsp()
            extensions.configure<LibraryExtension> {
                namespace = "app.tgcloud." + target.path.removePrefix(":").replace(':', '.')
                compileSdk = 37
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
            extensions.configure<KotlinAndroidProjectExtension> {
                compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
            }
        }
    }
}
