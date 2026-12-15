# Audit dan optimasi CI/CD (C5)

Tanggal audit: 2026-12-15 UTC. Branch PR Agen C mengikuti `arena/e69cb84d-kot-tel`.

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
