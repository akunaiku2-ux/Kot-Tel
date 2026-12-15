buildscript {
    dependencies {
        // APIs needed by detekt's AGP 9 and Kotlin built-in integrations; never apply legacy Kotlin Android.
        classpath("com.android.tools.build:gradle:9.5.3")
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin-api:2.4.10")
    }
}

plugins {
    alias(libs.plugins.detekt) apply false
}

val detektKtlintWrapper = libs.detekt.ktlint.wrapper

subprojects {
    apply(plugin = "dev.detekt")
    dependencies.add("detektPlugins", detektKtlintWrapper)
    extensions.configure<dev.detekt.gradle.extensions.DetektExtension> {
        buildUponDefaultConfig.set(true)
        config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    }
    tasks.withType<dev.detekt.gradle.Detekt>().configureEach {
        ignoreFailures.set(providers.gradleProperty("ciDetektReport").orNull == "true")
        reports.checkstyle.required.set(true)
        reports.checkstyle.outputLocation.set(layout.buildDirectory.file("reports/detekt/checkstyle.xml"))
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

// Placeholder / in-progress core modules may have test sources without discovered test cases yet
// (Agen B modules and :core:testing before contract-v0). Keep their test tasks usable in CI until
// the owning agent contributes test suites; discovered tests run normally.
listOf("transfer", "stream", "torrent", "fetch", "backup", "cache", "testing").forEach { module ->
    project(":core:$module").tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
        failOnNoDiscoveredTests = false
    }
}
