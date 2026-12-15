plugins {
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
}

subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    apply(plugin = "dev.detekt")
    extensions.configure<dev.detekt.gradle.extensions.DetektExtension> {
        buildUponDefaultConfig.set(true)
        config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    }
}

tasks.register("ktlintCheck") {
    dependsOn(subprojects.map { it.tasks.named("ktlintCheck") })
}

tasks.register("detekt") {
    dependsOn(subprojects.map { it.tasks.named("detekt") })
}
