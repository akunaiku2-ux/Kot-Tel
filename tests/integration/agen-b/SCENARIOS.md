# Skenario instrumentasi / perangkat Agen B

Status 2026-12-15: rancangan, belum dieksekusi karena tiada perangkat arm64 / APK build.

1. Fake gateway: enqueue upload 3 parts; force-stop sesudah part 2; restart app; assert part 1/2 tidak terkirim ulang dan part 3 selesai; source fingerprint berubah → restart dari awal.
2. Unduh Range file 3 part: `bytes=part0End-+10` harus melintasi boundary dengan bytes tepat; 416 di luar ukuran; checksum akhir cocok.
3. Loopback: bind 127.0.0.1 ephemeral, token valid 200/206, HEAD no-body, suffix Range, invalid token 404, unknown range 416, close session aborts readers.
4. Media3 internal: buka file, seek 5× ke posisi berbeda saat read berjalan, pause 2 menit / resume, cancel stale prefetch, assert offset/data tepat dan no leaked session.
5. External player: ACTION_VIEW chooser, player issue HEAD then GET Range, seek forward/back; test token expiration and teardown when caller disconnects.
6. Android 15 `dataSync` timeout test: compat `FGS_INTRODUCE_TIME_LIMITS`, reduce `data_sync_fgs_timeout_duration`; assert checkpoint then `stopSelf()` then WorkManager continuation.
7. Network: Wi-Fi → metered cellular → offline → restore; queued states update, no busy-loop, resumeAt cooling respects botpool.
8. Reboot, process death, low memory: jobs survive, partial files not published, no data loss; inspect Room & notification.
9. Backup: glob include/exclude, changed/unchanged fingerprint, 3 retained versions, restore to SAF and MediaStore, no overwrite without explicit caller policy.
10. Cache: active entry immune to eviction, max-size enforcement, low-disk, thumbnail cleanup, no plaintext leak in logs.
