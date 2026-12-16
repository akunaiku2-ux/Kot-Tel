# Build dan rilis

Panduan ini berlaku untuk checkout repository pada JDK 17 dan Android SDK yang memenuhi konfigurasi AGP. Jangan commit `local.properties`, kredensial, atau signing material.

## Prasyarat

- JDK 17 (CI memakai Temurin 17).
- Android SDK dengan compile SDK yang dikonfigurasi sebagai Android 37 minor API 1, target SDK 37, min SDK 26, dan Android Build Tools yang menyediakan `zipalign` serta `apksigner`.
- Atur `ANDROID_HOME` atau `ANDROID_SDK_ROOT`; Gradle juga dapat memakai `sdk.dir` lokal, tetapi jangan commit file `local.properties`.
- Gunakan wrapper repository (`./gradlew` atau `gradlew.bat`); Gradle wrapper dipin ke 9.9.4 beserta checksum.

## Build dan verifikasi debug

Di Linux/macOS atau shell Bash:

```bash
./gradlew --no-daemon help
./gradlew --no-daemon :app:assembleDebug
./gradlew --no-daemon check ktlintCheck detekt
scripts/verify-deps.sh
```

PowerShell:

```powershell
.\gradlew.bat --no-daemon help
.\gradlew.bat --no-daemon :app:assembleDebug
.\gradlew.bat --no-daemon check ktlintCheck detekt
```

Untuk menjalankan urutan verifikasi penuh yang sama dengan PR CI, gunakan:

```bash
scripts/ci-verify.sh
```

Skrip ini menjalankan seluruh task build/test/ktlint/Detekt, lalu `:app:lintDebug` pada invocation satu-worker terpisah. Saat ini konfigurasi tersebut memakai satu worker dan metaspace 1280 MiB; nilai default di `gradle.properties` untuk build biasa tidak diubah. Setelah verifikasi debug berhasil, CI juga memeriksa ABI/zip alignment dan mengunggah APK debug.

## Rilis lokal bertanda tangan

Skrip lokal membutuhkan keystore yang sudah ada **di luar repository**:

- Linux dengan Bash/GNU utilities: `scripts/build_release.sh`
- Windows PowerShell: `scripts/build_release.ps1`

Set variabel berikut di environment untuk proses build saja:

| Variable | Isi |
| --- | --- |
| `ANDROID_HOME` atau `ANDROID_SDK_ROOT` | Lokasi Android SDK |
| `ANDROID_KEYSTORE_PATH` | Path file keystore eksternal |
| `KEYSTORE_PASSWORD` | Password keystore |
| `KEY_ALIAS` | Alias key |
| `KEY_PASSWORD` | Password key |

Jangan menulis password ke command history, file proyek, issue, atau log. Kedua skrip menolak keystore yang tidak ditemukan sebelum menjalankan Gradle. Simpan backup keystore secara offline dan jangan pernah commit ke Git.

Output signed APK dan `SHA256SUMS` ditulis ke `dist/` (di-ignore oleh Git). Skrip memeriksa zip alignment, signature, dan bahwa native library yang disertakan hanya berada di `lib/arm64-v8a/`. Untuk memeriksa APK yang sudah dibuat:

```bash
scripts/verify-apk.sh dist/telegram-cloud-drive-arm64-v8a-release.apk --signed
```

## Perilaku GitHub Actions

- Pull request menjalankan full Debug verification serta memverifikasi dan mengunggah APK debug. Job release dilewati pada PR.
- Job Windows terpisah menjalankan `scripts/test_release_preflight.ps1` dengan dummy SDK, missing-keystore path, dan fake `gradlew.bat`. Windows preflight lulus di runs `49706949184`, `49708384330` (attempt 2), `49721719614`, dan `49722960100` (13s); tes ini hanya memastikan PowerShell menolak keystore hilang sebelum Gradle, bukan membangun atau menandatangani APK.
- Push ke `main` setelah job verify lulus menjalankan `:app:assembleRelease`; workflow menandatangani jika seluruh release secrets tersedia, jika tidak artifact diberi label unsigned dan tetap diverifikasi.
- Build release main yang pernah diverifikasi pada run `49535489112` menghasilkan APK **unsigned** karena secrets signing belum disediakan. Status tersebut bukan bukti release bertanda tangan.

Untuk lingkungan tanpa JDK/SDK atau tanpa perangkat uji, lihat [BUILD_FALLBACK.md](BUILD_FALLBACK.md). Untuk batas UI/data yang saat ini masih lokal, lihat [arsitektur Agen C](agen-c/ARCHITECTURE.md).
