# REA: Mahmud0808/TeleDrive

- Commit: `a1717e1d6cdcdb01f2201c44bd64397fbffc10c4`
- Lisensi: Apache-2.0; bahasa Kotlin dominan; KMP Android + desktop JVM, Room, Koin, WorkManager, Media3.

## Temuan terverifikasi

- `android/src/main/java/com/drdisagree/teledrive/core/media/PartedTelegramDataSource.kt:13-85`: `BaseDataSource`, DataSpec position/length, bounded read/callbacks. Catatan negatif: adapter menggunakan `runBlocking` di setiap operasi Telegram (`:81-85`); B tidak menyalin dan menggunakan suspend-friendly bounded executor/DataSource adapter dengan pembatalan.
- `desktop/src/main/kotlin/com/drdisagree/teledrive/desktop/media/MediaStreamServer.kt:17-45,63-118`: komentar menjelaskan koneksi player paralel, satu sumber dibagi dengan lock, token acak untuk decrypted bytes, loopback ephemeral port, GET/HEAD dan `Accept-Ranges`/206. Implementasi `parseRange` di `:129-149` tidak memadai untuk range malformed/unsatisfiable → B menulis parser ketat.
- `android/.../transfer/TransferQueueWorker.kt:29-73`: Worker menjadikan operasi foreground, drainer mengembalikan Completed/Interrupted dan notifikasi progres; pola relevan, tetapi layanan B perlu timeout Android 15.
- `android/.../transfer/CacheCleanupWorker.kt:10-26`: worker cache cleanup sederhana.
- `android/src/main/AndroidManifest.xml:5-22,268-286`: izin FGS, notification, wake lock, boot, battery/external storage. `permissions/AllFilesAccess.kt:9-20` dan `BatteryOptimization.kt:9-19` menunjukkan Intent settings.
- `MediaStorePartialDownload.kt:13-59`: `IS_PENDING`, token URI, append/truncate, publish/discard memberi pola crash-safe untuk destination.

## Aplikasi B

Referensi permissive dapat dipelajari, namun tidak ada kode yang dicopy. Room + WorkManager tetap Android-native; binding Hilt disediakan di tiap modul B.
