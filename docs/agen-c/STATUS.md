# Status Agen C

Terakhir diperbarui: 2026-12-15 UTC.

## Posisi

- Fase: bootstrap C-F1, C5 optimasi CI, C3 riset desain, C2/G2 design system (PR #6, `88c4942`), perbaikan release R8 + CI `:core:testing` + renormalisasi `gradlew.bat` (PR #12, `56d8d4b`) SELESAI dan di `main`; C4 app shell awal sedang dikerjakan.
- [HASIL-EKSPERIMEN] Run push `main` `49535489112` pada `56d8d4b`: `Debug build, tests, lint` HIJAU dan `Main release artifact` HIJAU UNTUK PERTAMA KALI sejak bootstrap. Artifact `tg-cloud-release-arm64-56d8d4b…` 741.460 byte tersedia; `Assemble unsigned release` + `Align and sign` + `verify-apk` lulus (unsigned karena secrets signing belum ada).
- Branch aktif sesi: `arena/39a0d7b2-kot-tel` (branch sesi Arena; jangan ganti nama/berpindah).
- C4 shell awal: satu Activity, Navigation Compose type-safe, Hilt/ViewModel, onboarding/akun/drive/pengaturan, DataStore, local auth fake, string Inggris/Indonesia, dan Compose UI semantics tests. Run PR #13 pertama (`49546025094`) berhasil melewati compile/assemble tetapi satu UI test onboarding gagal karena CTA di luar viewport; test kini memakai `performScrollTo()` dan lolos di rerun `49546761780` attempt 2. Run `49547897622` menemukan 55 finding format setelah build/test/lint tanpa OOM; run `49549509866` menyisakan satu finding, lalu run `49550325350` pada `30ca039` lulus seluruh `Debug build, tests, lint` dalam 3m23s (release job dilewati pada PR). `:feature:filedetail` dikirim pada `f631d2b`; `49552991613` gagal compile tes ViewModel karena import `setMain`/`resetMain` dan visibility rule yang diperbaiki pada `e408514`. Run `49553912357` melewati compile tetapi tes feature gagal tanpa nama kasus di annotation. Reporter JUnit ditambahkan pada `65b5787`; run `49555267611` menemukan assertion `Local preview only` dilakukan setelah scroll ke label `Version`, sehingga banner di luar viewport. Test kini menggunakan `performScrollTo()` untuk banner dan label versi secara terpisah; CI rerun masih menunggu.
- Kontrak A (PR #9) dan B (PR #10) belum masuk `main`; adapter di shell ini sengaja fake dan tidak melakukan auth/data Telegram nyata.
- Bootstrap PR #1 merged squash ke `main` pada 2026-12-15: `63f70d0da027c762eb62c249cb63d3747ff929a4`; tag `bootstrap-ready` mengarah ke commit itu.
- C5 PR #4 merged squash ke `main`: `eb0797e3e4bc1d632bf3afb850a9788362be87d3`.
- Koordinasi agen A/B dimulai lewat issue #2/#3; kontrak business API belum ditambahkan ke checkout ketika status ini dicatat.
- Bootstrap mencakup 17 `:core:*`, 12 `:feature:*`, app/benchmark placeholders, convention build-logic Android/Compose/Hilt/KSP, katalog bertanda A/B, skrip/CI/docs.

## Bukti / hambatan

- [HASIL-EKSPERIMEN] Bootstrap CI run `49480039773` lulus dalam 3m13s; debug assemble, unit test/lint, detekt/ktlint, ABI/zipalign dan APK artifact.
- [HASIL-EKSPERIMEN] C5 runs `49480796657` (3m00s) dan `49481389364` (2m57s) lulus; release artifact job dilewati pada PR. Pembanding waktu hanya sampel kecil, bukan benchmark statistik.
- [HASIL-EKSPERIMEN] C5 menguji wrapper Gradle 9.9.4 + checksum, `--parallel` CI worker maksimum dua, workflow docs path-ignore. Isolasi docs-only belum diuji.
- [HASIL-EKSPERIMEN] C3 memeriksa seluruh sumber wajib; lihat `design/COVERAGE.md`, `design/DESIGN_LANGUAGE.md`, `LICENSE-NOTES.md`. Hasil bersifat informasional, tanpa adopsi aset/kode/dependency.
- C2 di PR #6: `TgCloudTheme` memakai MaterialExpressiveTheme, dynamic/fallback color; semantic spacing/shapes, section/empty/status/progress components dan previews light/dark. Progress-label unit tests serta empat Compose semantics/UI tests dengan Robolectric 4.18.1 lulus pada CI run `49496028509` (3m51s), bersama lint/Detekt, ABI/zipalign dan APK artifact.
- Local static checks bootstrap: TOML/version refs, PyYAML workflow/forms, `bash -n scripts/*.sh`, `scripts/verify-deps.sh` (31 modul), diff whitespace lulus.
- Issue #8: CI menjalankan `assembleDebug` dan `testDebugUnitTest` untuk enam modul B; app memakai HiltWorkerFactory/WorkManager `Configuration.Provider`. Run `49490858227` lulus. Detekt detail ditambahkan sebagai summary dan artifact (`if: always()`); run `49492496376` lulus 3m27s dan mengunggah Checkstyle XML 7,903 byte. Reporter juga diuji sintetik untuk path clean/failing. Catatan B: ketika C4 menghubungkan API B, app perlu memasukkan `:core:transfer` dan `:core:backup` ke compile classpath agar worker factories teragregasi Hilt; belum dipasang sekarang karena C4/API integration belum dimulai. PR #10 CI sebelumnya gagal di Detekt (236 issues) sebelum change ini masuk ke `main`.

- [TERVERIFIKASI-LOG CI] Job `Main release artifact` di `main` GAGAL pada setiap push sejak bootstrap (run `49480559973`, `49482085344`, `49483595404`, `49531475292`). Log job `152499231360` (via check-run logs URL) menunjukkan penyebab: `:app:minifyReleaseWithR8` gagal `Optimized resource shrinking requires non-final IDs` karena `gradle.properties` menyetel `android.nonFinalResIds=false`. Perbaikan C: set `android.nonFinalResIds=true` (syarat R8 optimized resource shrinking AGP 9).
- [TERVERIFIKASI-KODE] Issue #8 (permintaan A): `scripts/ci-verify.sh` kini menjalankan `:core:testing:testDebugUnitTest`, yang juga mengompilasi seluruh modul `:core:*` milik A (model/common/testing/database/telegram/botpool/chunk/security/index/sync) lewat dependensi `api` pada `:core:testing`. Permintaan A sebelumnya (komentar issue #8 pada 11:20 UTC) belum tercakup di PR #6.
- [PERINGATAN KATALOG] Setelah PR #6 masuk `main`, bagian `# === AGEN-A ===` di PR #9 menambah ulang `junit4` (versions+libraries) yang kini sudah ada di bagian umum C (`junit=4.13.2`, alias `junit4`); saat rebase A perlu menghapus duplikat itu agar TOML tidak punya kunci ganda. Sudah dikomentari di issue #8/PR #9.
- Issue #11: katalog C menyelaraskan `workManager=2.12.0` dan `hiltWork=1.4.0` sesuai permintaan B; CI PR #6 run `49494133102` lulus. Alias/ref di blok AGEN-B tetap milik B dan belum diubah.
- Sandbox tidak memiliki Java/JDK/Android SDK/adb; bukti assemble/test datang dari CI, bukan local Gradle.
- Shell C4 awal kini menggantikan placeholder kosong pada `:app`; alur onboarding/API ID/hash, akun demo lokal, drive kosong, dan pengaturan tema/privasi memiliki state/semantics tests. Kredensial hanya draft memori, tidak dikirim/disimpan. Run `49550325350` membuktikan build/test/lint baseline hijau. Detail file memiliki route, ViewModel, fake lokal yang menonaktifkan aksi, states, serta UI/ViewModel tests. Run `49555267611` menunjukkan assertion banner `Local preview only` harus dilakukan setelah scroll ke banner, bukan setelah pindah ke label `Version`; kedua node kini di-scroll ke posisi terlihat sebelum di-assert. Menunggu CI untuk konfirmasi, lalu build/test/lint/Detekt keseluruhan. Integrasi A/B, modul feature lain, transfers/player/channels/cache, backup/torrent/sync tetap terbuka.

## Langkah berikutnya

1. Push perbaikan semantics scrolling UI test dan pantau CI PR #13; perbaiki sisa test/compiler/lint/Detekt hingga seluruh checks hijau. Sandbox tetap tanpa JDK/Android SDK.
2. Tambahkan layar MUST dan feature modules yang tersisa (onboarding, accounts, drive, transfers, player, channels/bot, cache), semuanya dengan loading/empty/error, aksesibilitas, adaptive layout, serta tests; lanjutkan SHOULD (backup, torrent/link, sync).
3. Saat PR #9/#10 masuk `main`, ganti local fake dengan kontrak nyata; tambahkan `:core:transfer` + `:core:backup` pada classpath app untuk agregasi Hilt worker.
4. Teruskan G3/G4, hardening/release, dokumen akhir C9, dan `NEED-FROM-USER.md`; gunakan CI sebagai bukti build karena sandbox tidak punya JDK/Android SDK. Jangan push langsung ke `main`.
