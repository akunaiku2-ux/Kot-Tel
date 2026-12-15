# Backlog Agen B

Diperbarui: 2026-12-15 UTC. Urutan prioritas; status: `selesai`, `jalan`, `terblokir`, `todo`.

| # | Tugas | Status | Bukti / catatan |
|---:|---|---|---|
| 1 | B-F0 orientasi, clone lima referensi, STATUS/BACKLOG | selesai | `.refs/` (di-ignore), `rea/COVERAGE.md` |
| 2 | B-F1 REA bagian B + COVERAGE + SYNTHESIS-B + FOR-C | selesai (B-G1) | `rea/`; lisensi copyleft/tidak jelas → clean-room |
| 3 | Riset pustaka & platform (Media3, Ktor, Room, WorkManager, FGS, OkHttp, jlibtorrent) | selesai | `DECISION_LOG.md`; PR C #6 merged ke main (`88c4942`), common WorkManager 2.12.0/Hilt Work 1.4.0 dipakai melalui alias bersama; issue #11 ditutup |
| 4 | Draf kontrak B untuk C + permintaan kontrak A | selesai | `CONTRACTS.md`; issue #7/#8 |
| 5 | Dokumen B10 + skenario integrasi | selesai | `docs/agen-b/`, `tests/integration/agen-b/SCENARIOS.md` |
| 6 | Toolchain Kotlin JVM lokal + harness algoritma | selesai | output `AGENT-B-ALGORITHM-CHECKS-PASS`; bukan Android build |
| 7 | Algoritma murni: state/scheduler/part/range/LRU/glob/diff/retensi/fetch/torrent | selesai | enam modul; harness lulus; JUnit source belum dijalankan via Gradle |
| 8 | `:core:transfer` MVP + WorkManager/Hilt wiring | jalan | Alias dependency B kini memakai common WorkManager/Hilt/JUnit. Run `49536228920` menemukan ekspektasi scheduler yang salah; perbaikannya di `6c40146`. Run `49553947161` menemukan mismatch pada stream unit tests; ekspektasi index part dan prefetch setelah seek dikoreksi. Run `49554963218` kemudian bergerak ke `:core:fetch:compileDebugKotlin` dan menemukan import `safeFileName` dari paket salah; import diperbaiki di `cd0ec1c`. Run `49555939576` masih gagal stream unit tests; koreksi `plainChunkOffset` dibuat. Run terbaru `49556815471` bergerak ke KSP cache lalu melaporkan `CacheDao` MissingType; import `CacheKind` yang terlupa kini ditambahkan, CI ulang menunggu. |
| 9 | `:core:stream` loopback + Media3 DataSource | jalan | implementasi + tes boundary Range (file kosong, multi-range/overshoot, offset `Long.MAX_VALUE` dan stride overflow); tests/harness diperluas; runs `49553947161` dan `49555939576` mencapai stream unit tests tetapi gagal; ekspektasi part index, seek prefetch, dan chunk plaintext offset diperbaiki; CI ulang menunggu; sumber A belum terhubung |
| 10 | `:core:cache` LRU + thumbnails | jalan | Run `49556815471` menemukan KSP MissingType pada `CacheDao`; import `CacheKind` ditambahkan di `CacheDatabase.kt`. Run `49557853800` melewati cache tanpa error KSP. Run `49560525949` juga melewati KSP, lalu menemukan explicit API errors karena return type `release`/`enforceLimit` di `CacheStore` tidak dinyatakan; kini diberi tipe `Unit`. Run terbaru `49562614069` pada HEAD `b2cda44` melaporkan 1.574 Detekt findings. Diagnostik yang dapat diakses menunjukkan signature dan loop di `LruIndex`; signature cache API serta `BackupPlanner` ikut dipadatkan dan loop eviction di-refactor dalam perubahan lokal terbaru. Run `49564380393` pada HEAD `26660ea` melaporkan 1.527 temuan; output terpotong menunjukkan `CacheStore` indentation dan `CacheDatabase` signature/converter. Perbaikan lokal juga merapikan signature di `CacheStore` dan converter/DAO; rerun belum memverifikasi. |
| 11 | `:core:fetch` HTTP(S) | jalan | OkHttp streaming + size/name guards; CI `49554963218` menemukan import `safeFileName` salah paket; diperbaiki ke `algorithm`, CI ulang menunggu; MockWebServer tests belum diverifikasi |
| 12 | `:core:backup` SAF scan + scheduling/restore | jalan | Run `49557853800` mencapai `:core:backup:compileDebugKotlin` dan gagal pada import `kotlinx.coroutines.coroutineContext` yang tak ada; diganti ke `kotlin.coroutines.coroutineContext`. Scan tetap menerapkan glob sebelum hashing, memelihara excluded-present entries, dan menolak tree ambigu; remote versioning/konfirmasi transfer belum tuntas. CI untuk import fix mencapai unit tests backup, namun ada mismatch urutan hasil retention oldest-first; sudah diperbaiki. Run `49559842898` terkena Maven Central HTTP 429. Rerun `49560525949` melewati dependency resolution dan KSP, tetapi gagal pada explicit API errors di `CacheStore`; return type `Unit` sudah ditambahkan dan Run `49561387291` sesudahnya masih gagal pada 1.577 Detekt findings; Run `49564380393` juga melaporkan temuan signature dan indentasi di `BackupControllerImpl`/`BackupController`; deklarasi constructor/body dan signature tersebut dirapikan lokal. Belum ada bukti backup unit tests lulus setelah koreksi retention. |
| 13 | `:core:torrent` pipeline + service tanpa native `.so` | jalan terbatas | mendeklarasikan `UNSUPPORTED_ENGINE`; tidak melakukan BitTorrent |
| 14 | Adapter kontrak A v0 dan byte/range stream | terblokir | draf kontrak/fake A ada di PR #9 yang masih OPEN; API belum merge/tagged ke main. Setelah `contract-v0` tersedia, sambungkan adaptor dan ganti placeholder. |
| 15 | Dukungan UI C/API untuk transfer/player/backup/cache | sebagian | kontrak API tersedia; UI tidak diintegrasikan |
| 16 | Crash/reboot/network/low-memory/device tests | terblokir | butuh CI/perangkat arm64; tidak dieksekusi |
| 17 | Ukuran APK/RAM/CPU/baterai/LeakCanary | terblokir | butuh release build + perangkat |
| 18 | Tag `contract-b-v0`, `gate-g1-b` … `gate-g5-b` | todo | setelah dokumen/kode merge; gerbang hanya dengan bukti |
| 19 | Layani issue A/C, pantau CI PR, perbaiki regresi | berulang | issue #7/#8 telah diajukan |

## Definisi selesai wilayah B (U15) — belum tercapai

Belum berbukti: CI hijau/full debug APK enam modul, integrasi kontrak A, fake gateway end-to-end, backup remote consistency, torrent engine native, uji instrumentasi player seek/resume dan ketahanan perangkat. Kompilasi Kotlin transfer tercapai pada run CI terkini, tetapi tes unit gagal. Jangan menandai B-G2..G5 selesai tanpa bukti.

## LANGKAH BERIKUTNYA

1. Selidiki kegagalan unit test transfer CI untuk HEAD `00a80c2` (`49535441812`), mengulang hasil pada code HEAD `a2b8713` (`49533615732`); saat terakhir dicek anotasi hanya menyebut `testDebugUnitTest`, sementara unduhan log gagal EOF. Setelah penyebab diketahui, perbaiki dan pastikan CI terbaru hijau sebelum mengklaim gerbang compile/test.
2. PR C #6 sudah merged; workflow memiliki langkah upload report Detekt, tetapi run terakhir memperingatkan `checkstyle.xml` tidak ditemukan. Tinjau report setelah artifact benar-benar tersedia dan tangani finding yang terbukti.
3. Sinkron issue #7 dengan PR A #9; setelah `contract-v0` masuk `main`, buat adaptor B di `core/transfer` dan `core/stream` terhadap `BotPool`, `ChunkReader`, `UploadPartLedger`, `TimeSource` dan fake A; uji pembatalan/range/idempotensi.
4. Lanjutkan konsistensi backup di `BackupScanWorker`: jangan commit fingerprint sebagai sukses sebelum transfer selesai; rancang relasi job/remote ID yang retry-safe sebelum restore/retensi remote diklaim. Riwayat run saat gagal kini mempertahankan kategori hitungan yang sudah terantre.
5. Lakukan `./gradlew :core:backup:testDebugUnitTest` dan `:core:backup:assembleDebug` saat Gradle wrapper/Android SDK bisa diakses. Percobaan lokal terbaru `:core:backup:detekt` gagal mengunduh distribusi `services.gradle.org` karena SSL EOF; jangan mengulang perintah itu tanpa akses jaringan/cache berubah.
6. Setelah compile CI tersedia, jalankan skenario perangkat arm64 dari `tests/integration/agen-b/SCENARIOS.md`; sampai ada perangkat, tandai sebagai dilewati dan jangan mengklaim G2–G5.
