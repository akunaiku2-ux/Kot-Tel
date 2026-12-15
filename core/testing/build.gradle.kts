import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.testing.TestDescriptor
import org.gradle.api.tasks.testing.TestListener
import org.gradle.api.tasks.testing.TestResult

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

// Temporary CI diagnostics for contract fakes; tests use synthetic data only.
tasks.withType<Test>().configureEach {
    addTestListener(object : TestListener {
        override fun beforeSuite(suite: TestDescriptor) = Unit
        override fun afterSuite(suite: TestDescriptor, result: TestResult) = Unit
        override fun beforeTest(testDescriptor: TestDescriptor) = Unit
        override fun afterTest(testDescriptor: TestDescriptor, result: TestResult) {
            if (result.resultType == TestResult.ResultType.FAILURE) {
                val details = result.exceptions.joinToString(" | ") { it.toString() }
                    .replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
                    .take(3000)
                val name = "${testDescriptor.className}.${testDescriptor.name}"
                logger.error("::error title=A contract test failed::$name: $details")
            }
        }
    })
}
