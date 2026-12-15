# Keterbatasan wilayah B (jujur, U7/U15)

2026-12-15 UTC.

1. **Belum ada kompilasi Android atas modul B.** Sandbox tidak menyediakan Android SDK, Gradle distribution, atau Maven/Google Maven untuk bash; CI (`scripts/ci-verify.sh`, milik C) saat ini hanya membangun `:app` dan menjalankan `ktlintCheck detekt`, sementara `:app` belum bergantung pada modul B. Algoritma murni sudah dikompilasi + dijalankan dengan Kotlin 2.4.10 JVM lokal; kode Android (Room/Media3/Ktor/WorkManager/Hilt/FGS) **belum terverifikasi oleh compiler**. Issue ke C diajukan agar tugas seluruh modul masuk CI. Jangan mengklaim hijau sebelum itu.
2. **Kontrak A v0 belum ada.** Port lokal tersedia, tetapi transfer gateway dan range-source yang dibind saat ini placeholder yang gagal eksplisit; fake end-to-end dan integrasi nyata ke `TgClient`/`BotPool`/`ChunkPlanner`/`DriveRepository` belum ada.
3. **Torrent belum bisa mengunduh dari jaringan BitTorrent.** Binding native belum disertakan (alasan di DECISION_LOG #6). `addMagnet` melaporkan `UNSUPPORTED_ENGINE`; policy/controller/service adalah kerangka, bukan pipeline transfer yang dapat dijalankan.
4. **Tidak ada perangkat arm64, kredensial uji, atau build release.** Uji nyata Telegram, uji instrumentasi Media3 seek/resume (pemutar internal & eksternal), uji ketahanan 24 jam, `dumpsys batterystats`, LeakCanary, ukuran APK/.so, dan angka RAM/CPU **belum dilakukan**. Tidak ada angka kinerja yang dikarang; lihat `PERFORMANCE-B.md`.
5. **Uji ketahanan crash/reboot belum dilakukan.** Force-stop/reboot/putus jaringan/rotasi/memori rendah butuh Android build dan perangkat; harness saat ini hanya algoritma murni.
6. **Skema Room belum diekspor** sebagai JSON versi; skema dan migrasi Room belum diverifikasi lewat KSP/Gradle. Belum ada migrasi v1→v2.
7. **Thumbnail video dari Telegram** menunggu API A; implementasi saat ini hanya decode/downsample gambar dan membatasi ukuran thumbnail non-gambar.
8. **R8/consumer-rules** disiapkan secara deklaratif, belum diuji dengan build release minified (tidak ada artefak release di sandbox).
9. **Izin `MANAGE_EXTERNAL_STORAGE`** bersifat opsional; pada perangkat dengan kebijakan lebih ketat restore harus lewat SAF.
10. **Ktor vs NanoHTTPD**: perbandingan ukuran APK belum terukur, hanya kualitatif; jangan diklaim lebih kecil.
11. **Backup konsistensi remote belum tuntas.** Scan SAF menghitung fingerprint dan menjadwalkan upload, tetapi belum menunggu transfer sukses untuk melakukan commit fingerprint/remote version; pengulangan dapat membuat upload duplikat dan restore masih terbatas.
12. **Kompilasi Android belum tersedia di sandbox.** ktlint dan harness JVM lulus, tetapi keduanya tidak memvalidasi Android/KSP/Hilt/Room/WorkManager/Ktor/Media3 compile.
13. **WorkManager Hilt factory di aplikasi belum dirakit.** `TransferDrainWorker`/`BackupScanWorker` memakai `@HiltWorker`; `:app` perlu memasang `HiltWorkerFactory` melalui `Configuration.Provider`. Diminta kepada C di issue #8; tidak mengubah file wilayah C.
14. **CI PR #10 merah pada Detekt.** Job berhenti di `:core:backup:detekt` (`233 issues`); task `assembleDebug` belum tercapai. Action log ter-redirect ke host blob yang diblokir sandbox; issue #8 meminta C mengekspos report supaya finding bisa ditangani, tidak menebak atau menekan aturan lint.
