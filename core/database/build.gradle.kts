import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.testing.TestDescriptor
import org.gradle.api.tasks.testing.TestListener
import org.gradle.api.tasks.testing.TestResult

plugins { id("app.tgcloud.android.library") }

kotlin { explicitApi() }

dependencies {
    api(project(":core:model"))

    testImplementation(libs.junit4)
    testImplementation(libs.robolectric)
}

// Temporary diagnostics: the CI log host is inaccessible from this environment.
tasks.withType<Test>().configureEach {
    addTestListener(object : TestListener {
        override fun beforeSuite(suite: TestDescriptor) = Unit
        override fun afterSuite(suite: TestDescriptor, result: TestResult) = Unit
        override fun beforeTest(testDescriptor: TestDescriptor) = Unit
        override fun afterTest(testDescriptor: TestDescriptor, result: TestResult) {
            if (result.resultType == TestResult.ResultType.FAILURE) {
                val details = result.exceptions.joinToString(" | ") { it.stackTraceToString() }
                    .take(3000).replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
                val name = "${testDescriptor.className}.${testDescriptor.name}"
                logger.error("::error title=A database test failed::$name: $details")
            }
        }
    })
}
