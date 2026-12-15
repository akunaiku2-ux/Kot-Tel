# Backlog Agen B

Diperbarui: 2026-12-15 UTC. Urutan prioritas; status: `selesai`, `jalan`, `terblokir`, `todo`.

| # | Tugas | Status | Bukti / catatan |
|---:|---|---|---|
| 1 | B-F0 orientasi, clone lima referensi, STATUS/BACKLOG | selesai | `.refs/` (di-ignore), `rea/COVERAGE.md` |
| 2 | B-F1 REA bagian B + COVERAGE + SYNTHESIS-B + FOR-C | selesai (B-G1) | `rea/`; lisensi copyleft/tidak jelas → clean-room |
| 3 | Riset pustaka & platform (Media3, Ktor, Room, WorkManager, FGS, OkHttp, jlibtorrent) | selesai | `DECISION_LOG.md`; PR C #6 telah menyelaraskan common pins WorkManager 2.12.0/Hilt Work 1.4.0 dengan CI head sebelumnya lulus; alias B tetap menunggu merge PR C |
| 4 | Draf kontrak B untuk C + permintaan kontrak A | selesai | `CONTRACTS.md`; issue #7/#8 |
| 5 | Dokumen B10 + skenario integrasi | selesai | `docs/agen-b/`, `tests/integration/agen-b/SCENARIOS.md` |
| 6 | Toolchain Kotlin JVM lokal + harness algoritma | selesai | output `AGENT-B-ALGORITHM-CHECKS-PASS`; bukan Android build |
| 7 | Algoritma murni: state/scheduler/part/range/LRU/glob/diff/retensi/fetch/torrent | selesai | enam modul; harness lulus; JUnit source belum dijalankan via Gradle |
| 8 | `:core:transfer` MVP + WorkManager/Hilt wiring | jalan | implementasi + ktlint; CI B untuk perubahan kode `49528397528` (HEAD `b0b076e`), docs-only `49528947118` (HEAD `f3ae44a`), dan HEAD sesi `1f17e42` (`49529500577`) merah di `:core:backup:detekt` (244 issues) sebelum assemble; annotation hanya memberi jumlah, dan workflow report C belum ada di base PR #10; C PR #6 head `d1f51b7` lulus run `49496791865` tetapi belum merge ke basis |
| 9 | `:core:stream` loopback + Media3 DataSource | jalan | implementasi + tes boundary Range (file kosong, multi-range/overshoot, offset `Long.MAX_VALUE` dan stride overflow); tests/harness diperluas, tetapi run Kotlin belum tersedia; sumber A belum terhubung |
| 10 | `:core:cache` LRU + thumbnails | jalan | implementasi + algoritma; Room/Android compile belum diverifikasi |
| 11 | `:core:fetch` HTTP(S) | jalan | OkHttp streaming + size/name guards; MockWebServer tests belum dijalankan |
| 12 | `:core:backup` SAF scan + scheduling/restore | jalan | scan menerapkan glob sebelum hashing, mempertahankan entri yang ada namun dikecualikan, menggagalkan query tidak lengkap, ID direktori berulang, atau path relatif ambigu, dan hanya merekonsiliasi setelah query tree lengkap; remote versioning dan konfirmasi transfer belum tuntas |
| 13 | `:core:torrent` pipeline + service tanpa native `.so` | jalan terbatas | mendeklarasikan `UNSUPPORTED_ENGINE`; tidak melakukan BitTorrent |
| 14 | Adapter kontrak A v0 dan byte/range stream | terblokir | draf kontrak/fake A ada di PR #9, belum merge; signature terakhir ditinjau pada `915ef6e`, head kini `6bf81b7`; CI `49528575259` lulus build/test/lint, tetapi PR belum merge/tagged dan API di `main` belum berubah |
| 15 | Dukungan UI C/API untuk transfer/player/backup/cache | sebagian | kontrak API tersedia; UI tidak diintegrasikan |
| 16 | Crash/reboot/network/low-memory/device tests | terblokir | butuh CI/perangkat arm64; tidak dieksekusi |
| 17 | Ukuran APK/RAM/CPU/baterai/LeakCanary | terblokir | butuh release build + perangkat |
| 18 | Tag `contract-b-v0`, `gate-g1-b` … `gate-g5-b` | todo | setelah dokumen/kode merge; gerbang hanya dengan bukti |
| 19 | Layani issue A/C, pantau CI PR, perbaiki regresi | berulang | issue #7/#8 telah diajukan |

## Definisi selesai wilayah B (U15) — belum tercapai

Belum berbukti: Android compile/CI enam modul, integrasi kontrak A, fake gateway end-to-end, backup remote consistency, torrent engine native, uji instrumentasi player seek/resume dan ketahanan perangkat. Jangan menandai B-G2..G5 selesai tanpa bukti.

## LANGKAH BERIKUTNYA

1. Sinkronkan commit lokal ke remote branch saat konektivitas GitHub pulih; terakhir diverifikasi local HEAD `83c8ea1`, remote `8511534`. Push gagal dua kali pada TLS handshake GnuTLS, bukan autentikasi.
2. Cek status PR #6/CI; setelah workflow C masuk `main`, jalankan `git fetch origin`, baca summary/Checkstyle artifact run B, dan bereskan `:core:backup:detekt` sebelum memperlakukan assemble sebagai bukti.
3. Sinkron issue #7 dengan PR A #9; setelah `contract-v0` masuk `main`, buat adaptor B di `core/transfer` dan `core/stream` terhadap `BotPool`, `ChunkReader`, `UploadPartLedger`, `TimeSource` dan fake A; uji pembatalan/range/idempotensi.
4. Lanjutkan konsistensi backup di `BackupScanWorker`: jangan commit fingerprint sebagai sukses sebelum transfer selesai; rancang relasi job/remote ID yang retry-safe sebelum restore/retensi remote diklaim. Riwayat run saat gagal kini mempertahankan kategori hitungan yang sudah terantre.
5. Lakukan `./gradlew :core:backup:testDebugUnitTest` dan `:core:backup:assembleDebug` saat Gradle wrapper/Android SDK bisa diakses. Percobaan lokal terbaru `:core:backup:detekt` gagal mengunduh distribusi `services.gradle.org` karena SSL EOF; jangan mengulang perintah itu tanpa akses jaringan/cache berubah.
6. Setelah compile CI tersedia, jalankan skenario perangkat arm64 dari `tests/integration/agen-b/SCENARIOS.md`; sampai ada perangkat, tandai sebagai dilewati dan jangan mengklaim G2–G5.
