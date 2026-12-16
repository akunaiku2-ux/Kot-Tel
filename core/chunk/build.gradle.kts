plugins { id("app.tgcloud.android.library") }

kotlin { explicitApi() }

dependencies {
    api(project(":core:common"))
    api(project(":core:model"))

    testImplementation(libs.junit4)
}
