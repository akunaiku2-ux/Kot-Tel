package app.tgcloud.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")
            configureHiltAndKsp()
            extensions.configure<ApplicationExtension> {
                namespace = "app.tgcloud.drive"
                compileSdk {
                    version = release(37) {
                        minorApiLevel = 1
                    }
                }
                defaultConfig {
                    applicationId = "app.tgcloud.drive"
                    minSdk = 26
                    targetSdk = 37
                    versionCode = 1
                    versionName = "0.1.0"
                    ndk.abiFilters += "arm64-v8a"
                    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                }
                testOptions.unitTests.isIncludeAndroidResources = true
                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }
                buildFeatures.compose = true
                buildTypes {
                    getByName("release") {
                        isMinifyEnabled = true
                        isShrinkResources = true
                        proguardFiles(
                            getDefaultProguardFile("proguard-android-optimize.txt"),
                            "proguard-rules.pro",
                        )
                    }
                }
                packaging.resources.excludes += setOf(
                    "/META-INF/{AL2.0,LGPL2.1}",
                    "META-INF/DEPENDENCIES",
                )
            }
        }
    }
}
