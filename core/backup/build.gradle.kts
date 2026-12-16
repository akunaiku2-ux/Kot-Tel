plugins { id("app.tgcloud.android.library") }

kotlin { explicitApi() }

dependencies {
    testImplementation(libs.junit4)
    implementation(project(":core:transfer"))
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.room.compiler)
    ksp(libs.androidx.hilt.compiler)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.robolectric)
}
