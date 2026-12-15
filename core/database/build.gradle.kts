plugins { id("app.tgcloud.android.library") }

kotlin { explicitApi() }

dependencies {
    api(project(":core:model"))

    testImplementation(libs.junit4)
    testImplementation(libs.robolectric)
}
