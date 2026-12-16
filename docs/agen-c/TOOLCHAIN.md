# Toolchain Agen C

Diperiksa 2026-12-15 UTC. Label bukti: **[DARI-DOKUMENTASI]** sumber publik resmi; **[TERVERIFIKASI-KODE]** contoh file upstream; **[REQUEST-AGEN-B]** pin yang diminta berdasarkan riset dokumentasi B; **[HIPOTESIS]** perlu dijalankan di CI sebelum dianggap lulus. Versi ini adalah baseline bootstrap, bukan klaim kompatibilitas menyeluruh.

| Komponen | Pin | Bukti / catatan |
|---|---:|---|
| JDK | 17 | [DARI-DOKUMENTASI] minimum AGP 9.x yang diriset; CI menggunakan Temurin 17. |
| Android Gradle Plugin | 9.5.3 | [TERVERIFIKASI-KODE] Android `compose-samples` Reply/JetNews version catalog; C5 CI run `49480796657` lulus. Kotlin Android plugin klasik tidak diterapkan: AGP 9 built-in Kotlin aktif. |
| Gradle wrapper | 9.9.4 | [DARI-DOKUMENTASI] latest release yang diperiksa 2026-12-15 dan tuple rekomendasi detekt 2.0.0-alpha.8. C5 CI run `49480796657` lulus di 9.9.4. SHA-256 wrapper distribution dipin. |
| Kotlin compiler plugin Compose / KGP | 2.4.10 | [HASIL-EKSPERIMEN] CI pada Kotlin metadata 2.5.0 gagal di Hilt 2.61 (`maximum supported version is 2.4.0`). Turun ke 2.4.10 agar metadata processor didukung. AGP 9.5 built-in Kotlin menerima KGP >=2.2.10; pasangan versi project terverifikasi di C5 runs `49480796657` dan `49481389364`. |
| KSP | 2.3.15 | [DARI-DOKUMENTASI] latest release KSP yang diperiksa, 2026-12-15; dokumentasi Kotlin menyebut dukungan KGP 2.3.20–2.4.x, AGP 8.13+, Gradle 8.13+, JDK 17+. Dipasang via plugin convention bersama Hilt; Kotlin diturunkan ke 2.4.10 agar berada dalam rentang KSP. |
| Dagger Hilt | 2.61 | [DARI-DOKUMENTASI] latest GitHub release google/dagger `dagger-2.61` saat diperiksa. Hilt plugin + KSP compiler dipasang lewat convention; app memakai `@HiltAndroidApp`. |
| AndroidX Hilt Work | 1.4.0 | [REQUEST-AGEN-B] pin stabil yang diminta berdasar riset dokumentasi B; app memakai HiltWorkerFactory. CI PR #6 run `49494133102` memvalidasi resolusi/kompilasi; modul B masih memakai alias namespaced dengan nilai sama. |
| WorkManager | 2.12.0 | [REQUEST-AGEN-B] pin stabil yang diminta berdasar riset dokumentasi B; app memakai `work-runtime-ktx` dan `Configuration.Provider`. CI PR #6 run `49494133102` memvalidasi resolusi/kompilasi. |
| Robolectric | 4.18.1 | [TERVERIFIKASI-KODE] latest release tag `robolectric-4.18.1` diperiksa via GitHub API; dipakai untuk Compose semantics/UI tests JVM di `:core:designsystem` dan app/features. Run `49496028509` memvalidasi Design System; CI run PR #13 `49610710687` memvalidasi tests shell dan feature pada head `55e55b7`. |
| Compose BOM | 2026.12.00 | [TERVERIFIKASI-KODE] Compose Samples menggunakan versi ini. Meliputi Compose 1.13.1 / Material 3 1.5.0 menurut catatan rilis yang ditinjau. |
| Navigation Compose | 2.10.2 | [DARI-DOKUMENTASI] POM AndroidX tersedia; type-safe `@Serializable` routes didukung sejak 2.8.0. Route app/features dikompilasi dan diuji pada CI PR #13 run `49610710687` (head `55e55b7`). |
| Lifecycle runtime Compose | 2.11.1 | [DARI-DOKUMENTASI] POM tersedia untuk `collectAsStateWithLifecycle`. Lifecycle 2.8+ memindahkan `viewModelScope` ke artifact utama; tidak menambah `lifecycle-viewmodel-ktx` yang kosong. |
| AndroidX Hilt ViewModel Compose | 1.4.0 | [DARI-DOKUMENTASI] POM/package API tersedia untuk `hiltViewModel()`; app shell dan feature ViewModels dikompilasi/diuji oleh CI PR #13 run `49610710687` (head `55e55b7`). |
| Kotlin serialization JSON / plugin | 1.13.0 / Kotlin 2.4.10 | [DARI-DOKUMENTASI] POM JSON dan marker plugin tersedia; plugin serialization dipasang pada app untuk route bertipe. |
| DataStore Preferences | 1.3.0 | [DARI-DOKUMENTASI] POM dan `PreferenceDataStoreFactory` API tersedia; hanya menyimpan onboarding/theme, bukan API credentials. |
| Coil Compose / network OkHttp | 3.3.0 | [TERVERIFIKASI-KODE] Coil README menyebut artifact dan API AsyncImage; dependency dipakai untuk thumbnail file. |
| LeakCanary | 3.0-alpha-9 | [DARI-DOKUMENTASI] artifact tersedia; dependency hanya `debugImplementation`. |
| Coroutines test | 1.11.0 | [DARI-DOKUMENTASI] POM tersedia; dipakai test local auth fake. |
| Compile / target SDK | 37.1 / 37 | [HASIL-EKSPERIMEN] PR CI pertama menemukan Compose 1.13.1 AAR memerlukan compileSdk 37.1. AGP DSL memakai `release(37) { minorApiLevel = 1 }`; targetSdk tetap 37. |
| minSdk | 26 | Kebutuhan proyek. |
| Resource IDs | `android.nonFinalResIds=true` | [TERVERIFIKASI-LOG CI] `:app:minifyReleaseWithR8` di `main` gagal `Optimized resource shrinking requires non-final IDs` bila `false` (run `49531475292`, job `152499231360`). AGP 9 + R8 optimized resource shrinking mensyaratkan ID non-final. |
| ktlint rules | detekt ktlint wrapper 2.0.0-alpha.8 | [DARI-DOKUMENTASI] detekt menyediakan ruleset wrapper `dev.detekt:detekt-rules-ktlint-wrapper`; plugin tidak dipakai langsung karena AGP 9 built-in Kotlin tidak mengekspos KGP KotlinSourceSet API yang diminta ktlint-gradle. |
| detekt | 2.0.0-alpha.8 (`dev.detekt`) | [DARI-DOKUMENTASI] minimum Gradle 8.14.3; rekomendasi toolchain dokumen detekt adalah Gradle 9.9.4/Kotlin 2.5.0/AGP 9.5.3. C5 CI memverifikasi Gradle 9.9.4 + Kotlin 2.4.10 (diturunkan karena kompatibilitas metadata Hilt 2.61) + AGP 9.5.3. |
| Actions | checkout 7.0.1; setup-java 6.3.0; setup-gradle 6.5.0; upload-artifact 7.0.2 | [DARI-DOKUMENTASI] tag/release terbaru diperiksa melalui GitHub API pada tanggal tersebut dan dipin dengan SHA di workflow. |

## Catatan verifikasi

- [TERVERIFIKASI-KODE] `android/compose-samples` Reply dan JetNews (clone shallow pada 2026-12-15): AGP 9.5.3, Kotlin 2.5.0, Compose BOM 2026.12.00, wrapper Gradle 9.6.0; memakai `org.jetbrains.kotlin.plugin.compose`, bukan `org.jetbrains.kotlin.android`.
- [TERVERIFIKASI-KODE] `android/nowinandroid` convention plugin memperlihatkan pola `build-logic` dan konvensi Android library/Compose. Referensi ini lebih lama (AGP 9.3.2, Kotlin 2.3.0), dipakai untuk bentuk struktur saja.
- [DARI-DOKUMENTASI] panduan AGP 9: built-in Kotlin default aktif; jangan menerapkan `org.jetbrains.kotlin.android` bersamaan. KSP dipakai, bukan kapt.
- **Belum dieksperimenkan lokal:** container ini tidak menyediakan `java`, Gradle, Android SDK, atau adb. Karena itu, `./gradlew help`, `assembleDebug`, dan lint belum menghasilkan bukti sukses di sandbox ini. CI menjadi verifikasi pertama; kegagalan kompatibilitas dicatat dan diperbaiki di PR.

## Perubahan versi

Perbarui satu toolchain utuh dalam PR terpisah, sertakan hasil CI dan catat di sini. A/B hanya mengedit blok katalog milik mereka; versi common/AGP/Compose dikelola C.
