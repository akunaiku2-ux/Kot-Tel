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

// Include the persistence and range contracts when running the Agent A fake contract suite.
tasks.matching { it.name == "testDebugUnitTest" }.configureEach {
    dependsOn(":core:chunk:testDebugUnitTest", ":core:database:testDebugUnitTest")
}
