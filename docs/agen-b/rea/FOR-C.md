# Temuan untuk Agen C — permukaan integrasi

- Kontrak UI yang boleh dipakai C ada di `../CONTRACTS.md`; C tidak menyentuh implementasi B.
- `TransferController.observeJobs()` menjadi sumber `:feature:transfers`; state `WAITING_COOLDOWN` harus menampilkan hitung mundur `resumeAtMillis`, `WAITING_NETWORK` tombol tidak perlu mengulang job, aksi pause/resume/cancel idempotent.
- `StreamSessionManager.mediaDataSourceFactory()` untuk pemutar internal Media3; `externalPlayerIntent()` untuk player lain. URL loopback bertoken hanya hidup selama sesi; jangan simpan URL/token di DB atau log.
- `BackupController` menyediakan rules/history/restore; UI dapat menunjukkan rule glob, folder layout, metered/wifi/charging, jumlah added/changed/unchanged, dan histori retensi.
- `CacheController.usage()` memberikan byte usage per kategori; tombol `clear(kind)` mengembalikan byte yang dibebaskan.
- `SystemRequirements.snapshot()` menginformasikan UI tentang notifikasi/storage/battery requirements dengan string-key agar UI dapat menjelaskan konsekuensi sebelum membuka Settings.
- Tidak perlu mengubah Gradle root atau CI untuk mengonsumsi B. Tapi CI saat ini hanya mengompilasi :app dan tidak menarik modul B; issue info ke C diperlukan agar `:core:*:testDebugUnitTest` dan `assembleDebug` B masuk `scripts/ci-verify.sh` (dimiliki C).
