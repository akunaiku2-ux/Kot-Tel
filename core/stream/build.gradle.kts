plugins { id("app.tgcloud.android.library") }

kotlin { explicitApi() }

dependencies {
    testImplementation(libs.agen.b.junit)
    implementation(project(":core:transfer"))
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.cio)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.datasource)
}
