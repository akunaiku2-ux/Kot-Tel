plugins { id("app.tgcloud.android.library") }

kotlin { explicitApi() }

dependencies {
    testImplementation(libs.agen.b.junit)
    implementation(project(":core:transfer"))
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.agen.b.androidx.work.runtime.ktx)
}
