# Fallback build / verifikasi

## Kapan memakai fallback

Gunakan prosedur ini bila mesin kerja atau sandbox tidak memiliki JDK 17, Android SDK yang sesuai, atau perangkat/emulator Android. Pada sandbox sesi C, `java`, Android SDK, `adb`, dan PowerShell tidak tersedia; karena itu build/test Android lokal tidak diklaim berhasil.

## Sumber bukti utama

Untuk perubahan pada source, Gradle, skrip, atau workflow, gunakan GitHub Actions sebagai verifikasi:

1. Push perubahan ke branch PR yang benar.
2. Tunggu job **Debug build, tests, lint** selesai; job ini menjalankan full `scripts/ci-verify.sh`, pemeriksaan ABI/zip alignment, dan upload artifact.
3. Periksa anotasi/summary dan artifact bila gagal. Jangan mengganti full check dengan task subset hanya agar job hijau.
4. Pada PR, job release memang dilewati. Validasi release hanya pada push `main`; periksa apakah artifact ditandatangani atau unsigned.

Full CI PR #13 run `49722960100` pada head `7904ede` lulus Debug build/tests/lint, Detekt, Bash dan PowerShell release-preflight, ABI/zipalign, serta APK upload dalam 8m49s. Job Windows selesai dalam 13s; release job dilewati karena PR. Run ini menguji missing-keystore guard saja, bukan build/sign release. Sebelumnya `49708384330` attempt 1 gagal saat resolve plugin Gradle serialization, tetapi attempt 2 dan run berikutnya lulus tanpa perubahan kode.

## Pemeriksaan lokal yang tidak memerlukan Android SDK

Pemeriksaan ini berguna untuk menemukan kesalahan sederhana, tetapi **bukan pengganti** kompilasi atau test Android:

```bash
bash -n scripts/*.sh
python3 scripts/test_report_detekt.py
scripts/test_release_preflight.sh
scripts/verify-deps.sh
git diff --check
```

`test_report_detekt.py` memeriksa ekstraksi failure Gradle untuk satu atau dua invocation. `test_release_preflight.sh` memastikan release script berhenti sebelum build bila path keystore tidak valid. Pemeriksaan PowerShell release script, Android build, unit/UI tests, lint, APK signing, install/launch, dan profiling tetap membutuhkan runner/mesin yang sesuai.

## Hal yang fallback tidak buktikan

- Tidak membuktikan apk dapat di-install/dijalankan pada perangkat ARM64 nyata.
- Tidak membuktikan Telegram authentication, transfer, indexing, backup, torrent, atau sync layanan nyata; C screens masih menggunakan local fakes/previews sampai kontrak dan services direview.
- Tidak membuktikan performa, konsumsi RAM/CPU/baterai, soak test, atau Macrobenchmark. `:benchmark` masih placeholder.
- Tidak membuktikan artifact release bertanda tangan kecuali job memverifikasi signature dengan secrets signing yang tersedia.

Langkah build dan signing lokal ada di [BUILD.md](BUILD.md). Jangan meminta pengguna memasang toolchain atau memasukkan secret ke repository sebagai pengganti CI.
