plugins { id("app.tgcloud.android.library") }

kotlin { explicitApi() }

dependencies {
    api(project(":core:common"))
    api(project(":core:model"))
    api(project(":core:telegram"))
}

// Temporary CI diagnostic: make Detekt's reports visible when the runner's log download is unavailable.
val printDetektReports = tasks.register("printDetektReports") {
    doLast {
        val reportDirectory = layout.buildDirectory.dir("reports/detekt").get().asFile
        if (!reportDirectory.exists()) {
            println("No Detekt report directory at ${reportDirectory.absolutePath}")
        } else {
            reportDirectory.walkTopDown()
                .filter { it.isFile && it.extension in setOf("xml", "txt", "sarif") }
                .forEach { report ->
                    println("=== DETEKT REPORT: ${report.relativeTo(projectDir)} ===")
                    println(report.readText())
                }
        }
    }
}

tasks.named("detekt").configure {
    finalizedBy(printDetektReports)
}
