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
