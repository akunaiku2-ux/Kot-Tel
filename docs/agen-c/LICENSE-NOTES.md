# Catatan lisensi Agen C

## Proyek dan referensi

- Repository ini memiliki `LICENSE` Apache-2.0 (file awal repo). Semua kode Agen C ditulis baru.
- `android/compose-samples`, commit `924e1b5587f54f1a8b48c39aee0f30c2f503f97d`, Apache-2.0; ditinjau sebagai referensi pola Gradle/Compose. Tidak ada kode/aset disalin.
- `android/nowinandroid`, commit `2982e63cb691ad49cd009aab43dc206fee6699c2`, Apache-2.0; ditinjau sebagai referensi convention plugins. Tidak ada kode/aset disalin.

## Dependensi langsung / build tools (bootstrap)

| Komponen | Koordinat / versi | Lisensi (status awal) |
|---|---|---|
| Android Gradle Plugin | `com.android.tools.build:gradle:9.5.3` | Apache-2.0 (Google Android build tools) |
| Kotlin Gradle Plugin | `org.jetbrains.kotlin:kotlin-gradle-plugin:2.5.0` | Apache-2.0 |
| Kotlin Compose compiler plugin | `org.jetbrains.kotlin:compose-compiler-gradle-plugin:2.5.0` | Apache-2.0 |
| Jetpack Compose BOM | `androidx.compose:compose-bom:2026.12.00` | AndroidX, Apache-2.0 |
| Activity Compose | `androidx.activity:activity-compose:1.13.0` | AndroidX, Apache-2.0 |
| ktlint rules wrapper | `dev.detekt:detekt-rules-ktlint-wrapper:2.0.0-alpha.8` | Apache-2.0 (bundled with detekt line; confirm in final license report) |
| detekt | `dev.detekt:detekt-gradle-plugin:2.0.0-alpha.8` (plugin id `dev.detekt`) | Apache-2.0 |
| Dagger Hilt | `com.google.dagger:hilt-android:2.61` + Gradle plugin | Apache-2.0 |
| KSP | `com.google.devtools.ksp:2.3.15` | Apache-2.0 |
| Gradle wrapper | Gradle 9.6.0 | Apache-2.0 |

This is an initial direct dependency inventory, **not** a resolved transitive license report. No Gradle license-report task could be run without JDK/SDK; C7.7 must generate/report the full resolved inventory and run a vulnerability audit before a release.
