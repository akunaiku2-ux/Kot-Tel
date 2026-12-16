# Log keputusan Agen C

## 2026-12-15 — Gradle di root repo
- **Konteks:** prompt mengizinkan Gradle di `/android` atau root; belum ada build files.
- **Opsi:** subfolder `android/` vs root.
- **Data:** CI sederhana dan semua modul berada langsung pada repo.
- **Keputusan:** root repository (`settings.gradle.kts` di root).
- **Membalikkan:** hanya jika struktur multi-platform tumbuh dan migrasi path/CI diuji.

## 2026-12-15 — Baseline Android build
- **Konteks:** perlu versi stabil sesuai tanggal sistem dan AGP 9.
- **Data awal:** Reply/JetNews Compose Samples memakai AGP 9.5.3, Kotlin 2.5.0, Compose BOM 2026.12.00, Gradle 9.6.0. Kotlin 2.5.0/AGP 9.5.3 belum berhasil dijalankan di sandbox.
- **[HASIL-EKSPERIMEN] CI:** Compose BOM 2026.12.00 (Compose 1.13.1) menolak compileSdk 37.0 dan meminta minimal 37.1. AGP 9 DSL mengatur `compileSdk { version = release(37) { minorApiLevel = 1 } }`; compile dan target SDK dipisah, target tetap 37.
- **[HASIL-EKSPERIMEN] CI:** Hilt 2.61 annotation processor gagal membaca Kotlin metadata 2.5.0 (batas metadata 2.4.0). Versi Kotlin compiler/Compose diturunkan ke 2.4.10, yang masih memenuhi minimum AGP built-in Kotlin dan rentang KSP 2.3.15.
- **Keputusan:** pin baseline tersebut; jangan terapkan `org.jetbrains.kotlin.android`, gunakan built-in Kotlin AGP. Ambil kompatibilitas nyata dari CI, bukan diasumsikan.
- **Membalikkan:** turunkan/ubah versi hanya jika CI membuktikan incompatibility, dengan tabel toolchain diperbarui.

## 2026-12-15 — Detekt
- **Konteks:** detekt stabil 1.23.8 lebih lama dari toolchain; detekt 2.0.0-alpha.8 mendukung Gradle modern dan memiliki rekomendasi compiler/AGP sesuai.
- **Keputusan:** pilih 2.0.0-alpha.8 dengan plugin ID `dev.detekt`; Gradle 9.6 wrapper memenuhi minimum yang didokumentasikan meski bukan tuple rekomendasi penuh. Pakai ktlint wrapper resmi `dev.detekt:detekt-rules-ktlint-wrapper` sebagai ruleset ktlint dalam detekt.
- **Bukti eksperimen:** ktlint-gradle 15.0.1 gagal pada AGP 9 built-in Kotlin karena plugin mencoba memuat `org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet`; menambah KGP classpath lalu memicu konflik kelas `BaseVariant` saat AGP 9 diaktifkan. Hindari KGP klasik.
- **Membalikkan:** pindah ke detekt stable/ktlint-gradle baru hanya jika kombinasi kompatibel dibuktikan CI.

## 2026-12-15 — Artefak rilis & ABI
- **Konteks:** distribusi sideload satu ABI dan tak boleh mengirim signing material ke Git.
- **Keputusan:** satu APK `arm64-v8a`, R8/shrinkResources untuk release, signing dilakukan lewat secret/env dan APK hanya sebagai artifact; `dist/*.apk` di-ignore.
- **Membalikkan:** perubahan distribusi harus mempertahankan hanya arm64 dan pemulihan kunci.

## 2026-12-15 — C5 CI parallelism dan wrapper
- **Konteks:** baseline CI penuh sukses 3m13s; workflow Android Kotlin hanya memakai Gradle.
- **Opsi:** simpan Gradle 9.6 / no parallel vs Gradle 9.9.4 + parallel CI (worker tetap dua).
- **Data:** detekt alpha.8 merekomendasikan Gradle 9.9.4; setup-gradle menandai 9.6.0 outdated. C5 CI run `49480796657` lulus dalam 3m00s, dibanding bootstrap `49480039773` 3m13s (satu observasi per kondisi; belum benchmark statistik).
- **Keputusan:** upgrade wrapper dengan checksum, jalankan `--parallel` hanya CI; tetap serial lokal. Abaikan docs-only workflow dengan paths-ignore; path source/build/workflow tetap menguji. Pertahankan berdasarkan CI pass dan waktu yang tidak regresi; validasi skip docs-only pada PR dokumentasi mendatang.
- **Membalikkan:** revert wrapper/flag/path filter bila run berulang menunjukkan regressi waktu/contention, Gradle CI gagal, atau required check tidak terlaksana pada perubahan relevan.

## 2026-12-15 — C3 referensi visual dan M3 Expressive
- **Konteks:** kebutuhan UI TG Cloud belum memiliki kontrak API bisnis A/B; riset desain wajib dilakukan sebelum Design System.
- **Sumber:** coverage dan snapshot lengkap di `design/COVERAGE.md`; ringkasan arahan implementasi di `design/DESIGN_LANGUAGE.md`.
- **Keputusan:** gunakan riset hanya sebagai panduan hierarchy/state clarity, adaptive layout, semantic M3 roles, aksesibilitas dan motion yang bermakna. Jangan mengambil kode/aset; Rhythm dan Orion GPL-3.0 menjadi inspirasi tingkat tinggi saja; Material 3 kit 2023 dianggap pra-Expressive. Tidak ada dependency/toolchain/UI yang berubah sebagai akibat riset.
- **Membalikkan:** finalisasi visual/token hanya setelah kebutuhan produk/brand dan kontrak A/B tersedia; API M3 harus cocok dengan BOM aktual dan diuji CI.

## 2026-12-15 — Branch dan workflow
- **Konteks:** instruksi master prompt menamai branch `agen-c/*`, sedangkan workspace Arena menetapkan branch sesi tetap `arena/39a0d7b2-kot-tel`.
- **Keputusan:** patuhi branch sesi Arena yang aktif; tidak mengganti/berpindah branch. PR diarahkan ke `main`; tidak ada push langsung ke `main`.

## 2026-12-15 — CI modul Agen B dan Hilt WorkManager
- **Konteks:** issue #8 meminta CI memverifikasi enam modul Agen B yang belum menjadi dependency app serta menyiapkan konfigurasi Hilt worker.
- **Keputusan:** jalankan `assembleDebug` dan `testDebugUnitTest` untuk transfer, stream, torrent, fetch, backup, dan cache. CI melaporkan source test hadir tetapi tidak menemukan test case pada placeholder; izinkan no-discovered-tests hanya pada test tasks modul ini. Jika Agen B menambahkan tes, Gradle tetap menjalankannya. App menginjeksi `HiltWorkerFactory` melalui `Configuration.Provider` dan menghapus hanya metadata `WorkManagerInitializer` dari Startup provider.
- **Bukti:** PR #6 CI run `49490858227` lulus dalam 3m21s, termasuk build, semua task test yang diminta, lint/Detekt, verifikasi APK, dan artifact.
- **Membalikkan:** hapus pengecualian no-discovered-tests per modul saat semua modul memiliki test suite yang terdeteksi; jangan mengubah ownership implementasi B.

## 2026-12-15 — Diagnostik Detekt lintas PR
- **Konteks:** komentar lanjutan issue #8 menyebut PR Agen B #10 gagal dengan banyak finding Detekt dan log artifact tidak dapat diakses dari sandbox.
- **Keputusan:** parse seluruh Checkstyle XML menjadi tabel job summary; pertahankan annotation singkat yang actionable dan upload semua Checkstyle report sebagai artifact meskipun langkah verifikasi gagal (`if: always()`). Kegagalan build tetap mempertahankan exit status Gradle.
- **Validasi:** shell syntax, kompilasi Python, dan tes sintetik report clean/failing lulus. CI run PR #6 `49491911011` hijau; langkah upload Detekt berhasil dan artifact `detekt-reports-172d02b871a8353a957d2425ba9ab9d7eb832c64` tersedia (7,903 byte). PR #10 perlu rerun setelah integrasi ke main agar findings sebenarnya ikut tersedia.
- **Membalikkan:** hapus artifact/summary hanya jika output menyebabkan batas ukuran/retensi bermasalah; jangan menonaktifkan Detekt findings atau menggagalkan kegagalan validasi Gradle.

## 2026-12-15 — Penyelarasan versi WorkManager / AndroidX Hilt
- **Konteks:** issue #11 menyatakan B meneliti pin stabil WorkManager 2.12.0 dan AndroidX Hilt Work 1.4.0; C sebelumnya memakai versi lebih lama (2.10.5/1.2.0).
- **Keputusan:** selaraskan pin common milik C ke 2.12.0 dan 1.4.0. Jangan mengedit katalog namespaced di blok AGEN-B; B dapat mengalihkannya ke common refs setelah perubahan tersedia.
- **Validasi:** CI PR #6 run `49494133102` lulus pada app WorkManager/Hilt configuration setelah pin diperbarui. PR #10 CI masih gagal di Detekt sebelum compile, sehingga belum menjadi bukti resolusi/kompilasi modul B.
- **Membalikkan:** kembali ke versi lebih lama hanya bila CI menunjukkan inkompatibilitas nyata dan bukan masalah kode.

## 2026-12-15 — Hilt worker aggregation di C4
- **Konteks:** issue #8 mencatat Hilt `@HiltWorker` factories dari modul library memerlukan modul tersebut pada compile classpath aplikasi.
- **Keputusan:** ketika C4 menghubungkan API B, app harus depend pada `:core:transfer` dan `:core:backup`; tidak menambah project deps pada bootstrap UI sekarang sebelum kontrak/API dipakai.
- **Membalikkan:** tinjau ulang bila ownership worker berpindah atau workers tidak lagi di modul tersebut; pertahankan aplikasi pada C-owned surfaces saja.

## 2026-12-15 — Compose semantics/UI tests JVM
- **Konteks:** backlog C2 meminta pengujian semantics aktual untuk progress, empty state, dan status banner; unit test label saja tidak mengeksekusi Compose.
- **Keputusan:** gunakan Compose UI test rule dengan Robolectric 4.18.1 agar tests berjalan pada `testDebugUnitTest` tanpa menambah emulator CI. Empat test memeriksa content descriptions dan teks yang tampil.
- **Validasi:** run `49494832236` gagal saat `compileDebugUnitTestKotlin`; reporter diperluas untuk memperlihatkan compiler diagnostics. Run `49495377522` menemukan import `assertExists` unresolved; diganti ke API `assertIsDisplayed`. CI run `49496028509` lulus dalam 3m51s termasuk UI tests baru.
- **Membalikkan:** jika test rule tidak kompatibel dengan Compose BOM aktual atau butuh banyak workaround, gunakan instrumentation tests hanya jika CI emulator memang tersedia; jangan hapus semantik coverage.

## 2026-12-15 — Perbaikan R8 resource shrinking (`nonFinalResIds`)
- **Konteks:** seluruh push ke `main` gagal di job `Main release artifact` → `Assemble unsigned release` → `:app:minifyReleaseWithR8`.
- **Bukti:** log job `152499231360` (run `49531475292`): `Optimized resource shrinking requires non-final IDs. Suggestion: opt back in ... android.nonFinalResIds=true`. Pesan yang sama menjadi penyebab kegagalan run `49480559973`, `49482085344`, `49483595404`.
- **Keputusan:** ubah `gradle.properties` menjadi `android.nonFinalResIds=true` (R8 optimized resource shrinking AGP 9 mensyaratkan ID non-final). Tidak menonaktifkan optimized resource shrinking dan tidak mematikan R8.
- **Membalikkan:** hanya jika AGP mengubah syarat R8; saat itu perbarui TOOLCHAIN/DECISION_LOG dan uji assembly release di CI.

## 2026-12-15 — `:core:testing` di CI (issue #8)
- **Konteks:** Agen A meminta task kompilasi/tes modul A dijalankan; PR #6 baru menjalankan task `:app`, `:core:designsystem`, dan enam modul B.
- **Keputusan:** tambahkan `:core:testing:testDebugUnitTest` di `scripts/ci-verify.sh`. Modul `:core:testing` memakai `api(project(...))` untuk sembilan modul A lain sehingga task ini mengompilasi seluruh sumber A dan menjalankan JUnit fake A.
- **Validasi:** akan dibuktikan CI run PR sesi ini (sebelum merge `main` hanya berisi placeholder `:core:testing`; setelah PR #9 masuk, task ini berlaku untuk kode A nyata).
- **Validasi CI:** run `49534761695` (PR #12) gagal karena `:core:testing:testDebugUnitTest` tidak menemukan test pada placeholder `main`; `failOnNoDiscoveredTests=false` ditambahkan untuk `:core:testing` di root `build.gradle.kts` sehingga tes yang ditemukan tetap berjalan dan kegagalan hanya hilang bila suite kosong. Setelah PR #9 di-merge, suite fake A nyata akan dieksekusi.
- **Membalikkan:** tetap dipertahankan; hapus pengecualian per modul saat semua modul punya suite test terdeteksi.

## 2026-12-15 — C4 app shell awal
- **Konteks:** A/B contract modules masih hanya tersedia pada PR terbuka, sementara C perlu segera menghasilkan APK/debug UI yang bisa diuji.
- **Keputusan:** pakai single Activity + type-safe Navigation Compose, Hilt ViewModels, `collectAsStateWithLifecycle`, DataStore untuk status onboarding/tema, Coil untuk thumbnail, serta StrictMode/LeakCanary hanya di debug. Tambahkan shell onboarding, akun, drive, dan pengaturan dengan state UDF serta Compose semantics tests.
- **Batas keamanan:** local `TelegramAuthState`/`TelegramClientProvider` fake hanya memajukan alur UI dan berlabel demo; tidak menghubungi Telegram. API ID/hash hanya draft memori yang dihapus saat lanjut, tidak disimpan atau dikirim. DataStore tidak memuat kredensial. Runtime permission belum diminta karena adapter `SystemRequirements` B belum terhubung.
- **Dependensi:** pin Navigation Compose 2.10.2, Lifecycle runtime Compose 2.11.1, AndroidX Hilt ViewModel Compose 1.4.0, serialization JSON 1.13.0, DataStore Preferences 1.3.0, Coil 3.3.0, LeakCanary 3.0-alpha-9, coroutines-test 1.11.0; artefak/POM diverifikasi. CI run `49547897622` berhasil compile/assemble, unit/UI tests, dan lint.
- **Validasi:** run CI PR #13 `49546025094` berhasil melewati compile/assemble tetapi satu assertion onboarding CTA gagal karena tombol berada di luar viewport UI test; dipulihkan dengan `performScrollTo()`. Pada rerun `49546761780` attempt 2, UI tests lolos; `:app:detekt` dan `:app:lintAnalyzeDebug` kemudian kehabisan Metaspace saat daemon dibatasi ke 512 MiB. `MaxMetaspaceSize` dinaikkan ke 768 MiB. Run `49547897622` selesai tanpa OOM tetapi reporter menolak 55 finding format. Perbaikan signature, urutan import, multi-condition `when`, dan body expression menurunkan temuan menjadi satu pada `49549509866`, lalu semua checks lulus pada run `49550325350` (3m23s, head `30ca039`). Perubahan feature detail yang lebih baru belum masuk run tersebut.
- **Membalikkan:** saat PR A/B tersedia, ganti app-local auth/drive fake dengan adapter ke kontrak nyata; pertahankan pemisahan data sensitif dan semua UI state/accessibility tests.

## 2026-12-15 — C4 detail file dalam feature module
- **Konteks:** C4 mensyaratkan satu feature module per layar utama, tetapi hanya shell app yang sebelumnya memiliki layar. Kontrak A/B masih ada di PR terbuka dan belum tersedia di `main`.
- **Keputusan:** implementasikan `:feature:filedetail` dengan `FileDetailRepository` sebagai seam lokal, ViewModel berbasis `StateFlow` (membatalkan request lama dan meneruskan cancellation), state loading/missing/error/content, layout berlebar maksimum, dan English/Indonesian resources. App menyediakan satu sample file lokal melalui typed route; share/download/play/delete tetap disabled sampai service pemilik tersedia. UI dan ViewModel tests memakai state/repository fakes; CI kini menjalankan test task feature ini.
- **Validasi:** resource XML/parity, batas 120 kolom, `git diff --check`, `bash -n scripts/ci-verify.sh`, `scripts/verify-deps.sh`, dan synthetic JUnit reporter check lulus secara lokal; sandbox tidak punya JVM/Android SDK. CI `49552991613` menemukan compile error test (`setMain`/`resetMain` imports dan rule visibility), diperbaiki pada `e408514`. Runs `49553912357`, `49555267611`, dan `49556244874` menemukan kegagalan UI tests; JUnit reporter di `65b5787` memudahkan diagnosis. Scroll assertions diperbaiki; run `49557256741` tidak lagi menemukan test failures, tetapi menemukan `LongMethod`. Run `49558473543` mengungkap `TooManyFunctions`/`FunctionSignature`, diperbaiki dengan memindahkan route ke `AppDestinations.kt`. Run `49559844209` menangkap akses private navigation extension lintas file, diperbaiki menjadi internal. Semua checks PR #13 akhirnya lulus di run `49560735291` pada head `00f5570` dalam 3m59s, termasuk build, unit/UI tests, lint/Detekt, ABI/zipalign dan APK artifact.

- **Membalikkan:** ganti sample repository dengan kontrak/index A saat masuk `main`; wire action callbacks ke controller B hanya setelah API terkait tersedia. Pertahankan tests dan jangan mengaktifkan aksi preview semu.

## 2026-12-15 — C4 Transfers lokal dan inert
- **Konteks:** layar Transfers diperlukan untuk C4, tetapi PR Agen B #10 masih terbuka dan `:core:transfer` di checkout masih berupa `ModuleMarker`; kontrak queue/action dan layanan transfer belum tersedia.
- **Keputusan:** tambahkan `:feature:transfers` dengan repository seam UI, ViewModel/StateFlow, loading/empty/error/retry, progress/cooldown yang bisa dibaca screen reader, serta adaptive grid. App menyediakan hanya data contoh lokal. Semua pause/resume/prioritize/cancel controls tetap hard-disabled dan tidak ada integrasi Telegram atau dependency ke `:core:transfer`.
- **Validasi lokal:** `scripts/verify-deps.sh` memeriksa 31 mapped modules; shell syntax, XML/parity placeholders English/Indonesian, Kotlin 120-column/whitespace, dan `git diff --check` lulus. Sandbox tidak memiliki Java/Android SDK, jadi build/test mengandalkan CI.
- **Validasi CI:** run `49564293568` menemukan hanya format `ClassSignature` pada `TransferQueueSnapshot`; diperbaiki pada `6acfe5e`. Run PR #13 `49565554230` pada head `6acfe5e` lulus Debug build, tests, lint/Detekt, ABI/zipalign dan upload APK dalam 4m04s; release artifact job dilewati pada PR.
- **Membalikkan:** ganti local repository dengan kontrak B saat merge dan wire controls hanya setelah controller/service benar-benar tersedia; jangan mengaktifkan aksi lokal preview.

## 2026-12-15 — C4 Onboarding feature module
- **Konteks:** Onboarding masih berada di `:app`, sedangkan C4 mengarahkan layar MUST ke feature modules terpisah.
- **Keputusan:** pindahkan screen, ViewModel, dan UI state ke `:feature:onboarding`; pindahkan pula resource Inggris/Indonesia dan UI/ViewModel tests. Pertahankan alur yang ada: API ID/hash hanya draf dalam ViewModel, di-clear sebelum keluar, tidak disimpan atau dikirim; tidak ada Telegram client integration.
- **Validasi lokal:** dependency direction (31 mapped modules), shell syntax, resource XML/key/placeholder parity, batas 120 kolom, dan whitespace checks lulus. Sandbox tidak memiliki JDK/Android SDK.
- **Validasi CI:** run `49576548840` menangkap import ordering dan file naming; diperbaiki pada `a6ddcae`. Run PR #13 `49577725585` pada head `a6ddcae` lulus Debug build/tests/lint, Detekt, ABI/zipalign, dan upload APK dalam 4m17s; release artifact job dilewati pada PR.
- **Membalikkan:** ubah alur penyimpanan kredensial hanya setelah secure-storage contract tersedia dan security implications ditinjau; jangan mengirim draft melalui adapter lokal.

## 2026-12-15 — CI Metaspace mitigation and failure diagnostics (issue #8)
- **Konteks:** Agen A melaporkan `OutOfMemoryError: Metaspace` di `:core:backup:kspDebugKotlin` dan Android lint pada run `49614617150`. Run `49615491012` kembali gagal dengan lint stack annotation; run terbaru A `49618565838` mengonfirmasi OOM di Android `LintCliClient`, tetapi anotasi tetap tidak memaparkan nama task. Actions log download dari sandbox berakhir EOF.
- **Keputusan:** override `org.gradle.jvmargs` hanya pada CI invocation ke `-Xmx2g -XX:MaxMetaspaceSize=1280m -Dfile.encoding=UTF-8`; tidak mengubah developer default di `gradle.properties`. Pertahankan build, seluruh tests, enam modul transfer/media, `ktlintCheck`, `detekt`, dan `:app:lintDebug`. Jalankan fase utama dengan satu worker tanpa `--parallel`, lalu lint pada invocation satu-worker; tetap jalankan lint meski fase utama gagal.
- **Diagnostik:** perluas reporter agar annotation/summary menampilkan failed task, `* What went wrong:`, dan root cause/OOM; tambahkan empat regression tests lokal, termasuk kasus dua invocation Gradle yang sama-sama gagal. Run A antara `49616676753` sempat menunjukkan compile failure pada `RoomPrototypeDatabaseTest.kt:74,76`; head berikutnya melewati error compile, sementara run terbaru `49618565838` kembali menunjukkan OOM lint. Keduanya berada di kode/branch Agen A; C tidak mengubahnya.
- **Validasi:** regression tests reporter, shell syntax, `git diff --check`, dependency direction (31 modul), dan Python AST parse lulus lokal. Full CI PR #13 run `49618097842` pada commit `c4e75d4` lulus dalam 7m15s; rerun `49620475308` pada follow-up `4b85314` juga lulus dalam 7m12s, termasuk build, tests/lint/Detekt, ABI/zipalign, dan APK upload. Release jobs dilewati. Ini memvalidasi konfigurasi di branch C, tetapi A-owned additions pada PR #14 perlu diuji ulang setelah patch C menjadi bagian dari base branch. Tidak ada test/build/lint coverage yang sengaja dihilangkan.
- **Membalikkan/lanjutan:** jika CI masih OOM, gunakan diagnostics/task metadata untuk menyesuaikan resource/parallelism atau pecah job secara eksplisit tanpa mengurangi mandatory coverage; jangan menaikkan batas lokal global tanpa bukti.

## 2026-12-15 — Fail-fast local release keystore validation
- **Konteks:** Bash release script sudah mewajibkan env variables tetapi baru menemukan path keystore yang tidak ada saat `apksigner` dipanggil setelah Gradle build. PowerShell memeriksa keberadaan environment entry, bukan nilai kosong atau validitas file.
- **Keputusan:** kedua script memeriksa keystore path sebagai file sebelum build dan memberi pesan eksplisit tanpa mencetak password. Tambahkan `scripts/test_release_preflight.sh` yang memastikan missing keystore berhenti sebelum wrapper/Gradle, lalu jalankan test itu di CI bersama reporter tests.
- **Validasi lokal:** shell syntax, regression preflight missing-key test, `git diff --check`, dan dependency-direction check lulus. PowerShell runtime tidak tersedia lokal; Windows missing-keystore smoke test terverifikasi oleh CI runs `49706949184`, `49708384330` (attempt 2), `49721719614`, dan `49722960100`, sedangkan full signed release tetap menunggu keystore/signing setup.
- **Status:** Bash `scripts/test_release_preflight.sh` lulus lokal dan pada full CI PR #13 runs `49627008424`, `49629391982`, `49631718022`, `49706949184`, `49708384330` (attempt 2), `49721719614`, serta `49722960100`. PowerShell fake-wrapper test lulus pada Windows job terbaru. Signed release tetap belum terbukti sampai ada artifact dengan signature yang diverifikasi.
