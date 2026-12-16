# Audit dan optimasi CI/CD (C5)

Tanggal audit: 2026-12-15 UTC. Branch sesi Agen C: `arena/39a0d7b2-kot-tel`.

## Audit baseline

- [TERVERIFIKASI-KODE] Repo Android Kotlin/Gradle: `settings.gradle.kts`, `gradle/libs.versions.toml`, wrapper; tidak ditemukan package manager Node/Rust/Flutter/Python aplikasi di workflow.
- [TERVERIFIKASI-KODE] Satu workflow `.github/workflows/ci.yml`. Cache Gradle hanya melalui `gradle/actions/setup-gradle` (tidak ada cache Gradle ganda pada setup-java); tidak ada cache teknologi yang tak dipakai.
- [TERVERIFIKASI-KODE] Trigger tunggal `pull_request` ke `main` dan `push` ke `main`; permissions minimum `contents: read`; action pin SHA; timeout per job; PR hanya debug; release hanya push main.
- [HASIL-EKSPERIMEN] PR bootstrap CI run `49480039773`: verify + debug APK + ABI/zipalign + artifact lulus dalam 3m13s setelah konfigurasi bootstrap. Ini baseline pertama yang seluruh alur build-nya lulus, bukan median statistik.
- [HASIL-EKSPERIMEN] Debug artifact diverifikasi oleh `scripts/verify-apk.sh`; instrumentasi arm64/emulator tidak disiapkan/tersedia, tidak diklaim berjalan.

## Perubahan C5 dalam PR optimasi

1. Upgrade Gradle wrapper dari 9.6.0 ke 9.9.4, dengan SHA-256 resmi pin. Alasan: selaras rekomendasi detekt 2.0.0-alpha.8 dan menghilangkan warning lifecycle dari setup-gradle.
2. Aktifkan eksekusi Gradle paralel khusus CI (`--parallel`, max workers tetap 2 dari `gradle.properties`); lokal tetap `org.gradle.parallel=false` demi batas RAM.
3. Abaikan docs-only (`docs/**`, `**/*.md`) untuk PR/push Android workflow. Perubahan workflow/build/source/config tetap memicu job; PR yang hanya mengubah dokumentasi tidak memerlukan build APK.
4. Cache Gradle tetap satu jalur melalui setup-gradle. Permissions, SHA pin, timeout, artifacts/retention, release concurrency no-cancel, signed-if-secrets / unsigned fallback tetap dipertahankan.

## Verifikasi optimasi

- [HASIL-EKSPERIMEN] C5 PR #4 run `49480796657` lulus: Gradle 9.9.4 wrapper, `--parallel`, debug assemble, test/lint, detekt+ktlint wrapper, ABI/zipalign dan APK artifact. Job 3m00s.
- Perbandingan bootstrap run `49480039773` 3m13s → `49480796657` 3m00s: 13 detik (sekitar 6.7%) lebih cepat. Hanya satu run per kondisi; tidak cukup untuk menganggapnya median/benchmark statistik. Hasil ini tidak menunjukkan regressi, flag `--parallel` dipertahankan dengan max workers 2.
- Gradle 9.9.4 menghilangkan notice `Gradle 9.6.0 is out of date` yang terlihat di CI baseline.
- Workflow CI pada PR ini sendiri mengubah `.github/workflows/ci.yml`, sehingga run terpicu dan memastikan perubahan workflow/build tetap dicek.
- `paths-ignore` docs-only mengikuti konfigurasi GitHub; belum dilakukan uji commit docs-only terpisah agar tidak membuat PR kosong/required-check ambigu. Keputusan: review ulang ketika PR dokumentasi saja berikutnya, dan jangan jadikan status Android sebagai mandatory check untuk path yang sengaja di-ignore tanpa kebijakan repo.

Kecepatan relatif dinilai dari elapsed job; bila run berulang kelak menunjukkan regresi atau contention, lepaskan flag `--parallel` dan catat hasil.

## Follow-up Metaspace / full-coverage CI (issue #8, 2026-12-15)

- **Bukti:** Agen A melaporkan run `49614617150` gagal dengan `java.lang.OutOfMemoryError: Metaspace` pada `:core:backup:kspDebugKotlin` dan lint analysis. Run `49615491012` kembali gagal dengan lint stack yang tidak membawa root cause penuh; unduhan hosted log dari sandbox berakhir EOF. Run A `49618565838` menunjukkan `OutOfMemoryError: Metaspace` di Android `LintCliClient`. PR #14 head terbaru `8cfc562` run `49721295288` kembali gagal pada lint worker; annotation hanya menampilkan `AndroidLintWorkAction` dan tidak menunjukkan root cause/task lengkap. Hosted job-log download kembali berakhir EOF. OOM eksplisit terakhir tetap `49618565838`. Run `49616676753` sempat gagal compile test `RoomPrototypeDatabaseTest.kt:74,76`, namun terjadi pada head antara. PR #14 masih berbasis `main` (`5820091`), belum memakai patch C.
- **Mitigasi C:** `scripts/ci-verify.sh` memberi invocation CI `MaxMetaspaceSize=1280m` melalui `org.gradle.jvmargs`, tanpa mengubah default developer di `gradle.properties`. Fase pertama mempertahankan seluruh task debug assemble, seluruh unit/UI test yang ada, `:core:testing:testDebugUnitTest`, enam modul transfer/media (`transfer`, `stream`, `torrent`, `fetch`, `backup`, `cache`), `ktlintCheck`, dan `detekt`, dengan satu worker (tanpa `--parallel`). `:app:lintDebug` tetap dijalankan di invocation Gradle kedua, dibatasi satu worker, dan dijalankan juga ketika fase pertama gagal agar coverage tidak bergantung pada hasil fase pertama.
- **Diagnostik:** `scripts/report-detekt.py` mengekstrak failed task, bagian `* What went wrong:`, serta error/Metaspace cause agar annotation dan step summary berguna ketika hosted job log tidak dapat diambil. Regression tests memeriksa KSP/Metaspace, lint task/cause, dan output sukses.
- **Validasi GitHub Actions:** commit `c4e75d4` menjalankan full PR #13 CI sebagai run `49618097842`; debug build, seluruh task tests/lint/Detekt, ABI/zipalign, dan debug APK upload lulus dalam 7m15s. Docs follow-up `4b85314` lulus pada `49620475308` (7m12s), regression-test commit `b112f9c` pada `49622774693` (7m46s), release-hardening commit `29d9479` pada `49627008424` (6m48s), docs follow-up `6ec07c4` pada `49629391982` (6m21s), Windows-preflight head `dcfd394` pada `49706949184` (full Debug 7m50s; Windows 11s), head `defb123` pada `49708384330` attempt 2 (full Debug 9m03s; Windows 12s), head `23e7beb` pada `49721719614` (7m35s; Windows 12s), dan head `7904ede` pada `49722960100` (8m49s; Windows 13s). Attempt 1 pada `49708384330` gagal me-resolve plugin serialization Gradle `2.4.10`; full retry dan run berikutnya lulus. Bash dan PowerShell preflight lulus; release job dilewati karena PR. Run A terbaru `49721295288` pada PR #14 head `8cfc562` kembali gagal pada lint worker dengan stack tanpa root cause/task lengkap; log job berakhir EOF. PR #14 masih berbasis `main` tanpa patch C; rerun full A-owned task set setelah perubahan C terintegrasi dan jangan menghapus atau mempersempit coverage untuk mengatasi OOM. Regression tests reporter (4 kasus), shell syntax, `git diff --check`, dependency direction (31 mapped modules), dan Python AST parse juga lulus lokal.
- **Release preflight:** kedua release script memvalidasi path keystore sebelum Gradle. `scripts/test_release_preflight.sh` membuktikan Bash script gagal cepat tanpa key; test lokal dan full CI runs `49627008424`, `49629391982`, `49631718022`, `49706949184`, `49708384330` attempt 2, `49721719614`, serta `49722960100` lulus. Job `windows-latest` pada run terbaru menjalankan PowerShell missing-keystore test memakai fake `gradlew.bat` dan lulus dalam 13s, tanpa SDK/signing. Runtime Windows tetap tidak tersedia di sandbox; signed release belum tervalidasi.
