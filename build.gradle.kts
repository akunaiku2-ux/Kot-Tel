buildscript {
    dependencies {
        // API-only for detekt's Android Kotlin integration; do not apply the legacy Kotlin Android plugin.
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin-api:2.5.0")
    }
}

plugins {
    alias(libs.plugins.detekt) apply false
}

subprojects {
    apply(plugin = "dev.detekt")
    val catalog = extensions.getByType<org.gradle.api.artifacts.VersionCatalogsExtension>().named("libs")
    dependencies.add("detektPlugins", catalog.findLibrary("detekt-ktlint-wrapper").get())
    extensions.configure<dev.detekt.gradle.extensions.DetektExtension> {
        buildUponDefaultConfig.set(true)
        config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    }
}

tasks.register("ktlintCheck") {
    group = "verification"
    description = "Runs detekt with the ktlint wrapper rule set across Android modules."
    dependsOn(subprojects.map { it.tasks.named("detekt") })
}

tasks.register("detekt") {
    dependsOn(subprojects.map { it.tasks.named("detekt") })
}
