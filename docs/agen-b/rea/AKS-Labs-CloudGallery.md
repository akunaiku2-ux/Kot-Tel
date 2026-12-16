# REA: AKS-Labs/CloudGallery

- Commit: `9a55b2f5f253420cbd09f581263020f88bd1e24c`
- Lisensi: API mengembalikan GPL-3.0; repo juga berisi `LICENSE-APACHE-2.0.md` sehingga status multi-lisensi ambigu. Perlakukan GPL-safe; tidak menyalin.
- Bahasa utama Kotlin; aplikasi Android, Room, WorkManager, Hilt (periksa build), layanan foreground.

## Temuan terverifikasi

- `app/src/main/java/com/akslabs/cloudgallery/data/localdb/entities/UploadQueue.kt:8-30`: queue persisten dengan URI sumber, checksum, status, retry count, timestamps, WorkManager ID. Status string raw adalah kelemahan; B menggunakan enum/state machine yang ketat.
- `workers/CloudPhotoSyncWorker.kt:17-94`: `CoroutineWorker`, set foreground, alir progres, hasil Success/Failure/Retry. Perhatian: `catch (Exception)` pada `:80-82` bisa memakan cancellation; B meneruskan `CancellationException`.
- `workers/DailyDatabaseBackupWorker.kt`, `PeriodicDbExportWorker.kt`, `PeriodicPhotoBackupWorker.kt` menunjukkan pemisahan schedule periodic dan event-driven worker.
- `services/CloudPhotoSyncService.kt` dan `UploadQueueDao.kt` menjadi area lanjut untuk melihat batching/idempotency saat perubahan B berikutnya.

## Aplikasi B

Konsep antrian Room + worker; status state enum dan cancellation dipertahankan secara eksplisit. Kode ditulis ulang dalam Kotlin.
