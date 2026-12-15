import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

plugins { id("app.tgcloud.android.library") }

kotlin { explicitApi() }

dependencies {
    api(project(":core:botpool"))
    api(project(":core:chunk"))
    api(project(":core:common"))
    api(project(":core:database"))
    api(project(":core:index"))
    api(project(":core:model"))
    api(project(":core:security"))
    api(project(":core:sync"))
    api(project(":core:telegram"))

    testImplementation(libs.junit4)
}

// Temporary CI diagnostic: emit all Detekt findings in one annotation, avoiding annotation caps.
val printDetektReports = tasks.register("printDetektReports") {
    doLast {
        val reportDirectory = layout.buildDirectory.dir("reports/detekt").get().asFile
        val findings = mutableListOf<String>()
        if (reportDirectory.exists()) {
            reportDirectory.walkTopDown()
                .filter { it.isFile && it.extension == "xml" }
                .forEach { report ->
                    val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(report)
                    val files = document.getElementsByTagName("file")
                    for (fileIndex in 0 until files.length) {
                        val fileNode = files.item(fileIndex)
                        val reportPath = fileNode.attributes.getNamedItem("name").nodeValue
                        val sourceFile = File(reportPath)
                        val modulePath = projectDir.relativeTo(rootProject.projectDir).path
                        val repositoryPath = when {
                            sourceFile.isAbsolute -> sourceFile.relativeTo(rootProject.projectDir).path
                            reportPath.startsWith("$modulePath/") -> reportPath
                            else -> projectDir.relativeTo(rootProject.projectDir).resolve(sourceFile).path
                        }
                        val errors = fileNode.childNodes
                        for (errorIndex in 0 until errors.length) {
                            val error = errors.item(errorIndex)
                            if (error.nodeName != "error") continue
                            val line = error.attributes.getNamedItem("line")?.nodeValue ?: "1"
                            val message = error.attributes.getNamedItem("message")?.nodeValue ?: "Detekt finding"
                            val rule = error.attributes.getNamedItem("source")?.nodeValue ?: "unknown rule"
                            findings += "$repositoryPath:$line [$rule] $message"
                        }
                    }
                }
        }
        if (findings.isEmpty()) {
            println("::notice title=Detekt report::No XML findings found; diagnostic finalizer executed.")
        } else {
            val chunks = findings.chunked(20)
            chunks.forEachIndexed { index, chunk ->
                val summary = "Findings ${index + 1}/${chunks.size}: " + chunk.joinToString(" | ")
                val escapedSummary = summary
                    .replace("%", "%25")
                    .replace("\r", "%0D")
                    .replace("\n", "%0A")
                println("::error title=Detekt report chunk ${index + 1}/${chunks.size}::$escapedSummary")
            }
        }
    }
}

tasks.named("detekt").configure {
    finalizedBy(printDetektReports)
}
