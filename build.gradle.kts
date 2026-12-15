plugins {
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
}

subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    apply(plugin = "io.gitlab.arturbosch.detekt")
}

tasks.register("ktlintCheck") {
    dependsOn(subprojects.map { it.tasks.named("ktlintCheck") })
}

tasks.register("detekt") {
    dependsOn(subprojects.map { it.tasks.named("detekt") })
}
