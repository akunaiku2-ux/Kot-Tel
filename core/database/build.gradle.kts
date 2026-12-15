plugins {
    id("app.tgcloud.android.library")
    alias(libs.plugins.a.room)
}

kotlin { explicitApi() }

room { schemaDirectory("$projectDir/schemas") }

dependencies {
    api(project(":core:model"))
    implementation(libs.a.room.runtime)
    ksp(libs.a.room.compiler)

    testImplementation(libs.junit4)
    testImplementation(libs.robolectric)
}

// Temporary CI diagnostics: the full GitHub Actions log cannot be downloaded in this environment.
gradle.taskGraph.afterTask(
    KotlinClosure2<org.gradle.api.Task, org.gradle.api.tasks.TaskState, Unit>({ task, state ->
        val failure = state.failure
        if (task.path == ":app:lintDebug" && failure != null) {
            val chain = generateSequence(failure as Throwable?) { it.cause }
                .take(8).joinToString(" | ") { it.toString() }
                .take(3000).replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
            logger.error("::error title=Lint failure cause::$chain")
        }
    }),
)
