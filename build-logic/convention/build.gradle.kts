import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `kotlin-dsl`
}

group = "app.tgcloud.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
}

dependencies {
    implementation(libs.android.gradle.plugin)
    implementation(libs.kotlin.gradle.plugin)
    implementation(libs.compose.compiler.gradle.plugin)
    implementation(libs.hilt.gradle.plugin)
    implementation(libs.ksp.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("androidLibrary") {
            id = "app.tgcloud.android.library"
            implementationClass = "app.tgcloud.buildlogic.AndroidLibraryConventionPlugin"
        }
        register("androidComposeLibrary") {
            id = "app.tgcloud.android.compose.library"
            implementationClass = "app.tgcloud.buildlogic.AndroidComposeLibraryConventionPlugin"
        }
        register("androidApplication") {
            id = "app.tgcloud.android.application"
            implementationClass = "app.tgcloud.buildlogic.AndroidApplicationConventionPlugin"
        }
        register("androidFeature") {
            id = "app.tgcloud.android.feature"
            implementationClass = "app.tgcloud.buildlogic.AndroidFeatureConventionPlugin"
        }
    }
}
