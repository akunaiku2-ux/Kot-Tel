# B REA Coverage — transfer / stream / torrent / backup / cache

Tanggal inventaris: `date -u` → 2026-12-15 UTC. Lima repo utama U11 sudah clone shallow di `.refs/` (direktori di-ignore). TIDAK ada kode referensi dicopy. Lisensi dicek melalui GitHub API; bytecode implementasi dibaca manual sesuai `LICENSE-NOTES.md`.

| Repo | Commit clone | Lisensi SPDX | Bahasa utama (GitHub API) | Stack terlihat | Fokus dianalisis |
|---|---|---|---|---|---|
| `tgdrive/teldrive` | `2e8a57a98a1f87dc9b8501a306a8410b45c3b365` | NOASSERTION; LICENSE tidak ada | Go, TypeScript | Go HTTP API, PostgreSQL/sqlc, gotd MTProto, web UI | upload lease/checksum, download range, cache metadata |
| `Mahmud0808/TeleDrive` | `a1717e1d6cdcdb01f2201c44bd64397fbffc10c4` | Apache-2.0 | Kotlin, HTML | Kotlin Multiplatform, Android/Compose, Room, Koin, WorkManager, Media3; desktop JVM | service antrian, Media3 DataSource, server loopback, cache/permissions |
| `daveragos/telegrive` | `ff6e448425e2beddd60833458963ae0be01b7d6c` | GPL-3.0 | Dart, Kotlin | Flutter/Riverpod, TDLib (`handy_tdlib`), Room/SQLite, Dart HttpServer | range/loopback, adaptive read-ahead, backup rules, cache eviction |
| `AKS-Labs/CloudGallery` | `9a55b2f5f253420cbd09f581263020f88bd1e24c` | GPL-3.0; repo juga memuat LICENSE-APACHE-2.0 (ambigu → GPL-safe) | Kotlin | Android Kotlin, Room, WorkManager, foreground services, Telegram | queue entity, periodic sync worker |
| `caamer20/Telegram-Drive` | `e73f676f09a9e8ad6c406050ecdedb63770557d5` | GPL-3.0 | Rust, TypeScript | Tauri desktop (Rust + React/TS), SQLite, envelope encryption | resumable upload checkpoint, crypto-aware Range mapping |

## Cakupan isi

| Perilaku | Referensi | Catatan modul B |
|---|---|---|
| Upload part idempotent | teldrive `internal/transfer/upload.go:38-46,106-140,256-304` | `PartLedger` + checksum + lease; clean-room |
| Download range lintas part | teldrive `internal/transfer/download.go:468+` | `PartRangeMapper` diuji dengan random property cases |
| Cache hit tidak melewati auth | teldrive `internal/transfer/download_cache.go:15-64` | cache B dipisah metadata dan data; source A tetap otorisasi |
| Loopback token + Range | TeleDrive `desktop/.../MediaStreamServer.kt:17-45,63-118` | token per sesi, host 127.0.0.1, HEAD/GET, 200/206/416 |
| Media3 direct source | TeleDrive `android/.../PartedTelegramDataSource.kt:13-85` | implementasi B gunakan `DataSource` dan batasi runBlocking; tidak menyerap pola runBlocking reference |
| FGS queue | TeleDrive `android/.../TransferQueueWorker.kt:29-73` | checkpoint + FGS hanya saat user-trigger; WorkManager pelanjut |
| Cache janitor | telegrive `lib/features/space/data/cache_janitor.dart:15-100` | LRU skip entry aktif + ruang kosong; tidak menyalin kode GPL |
| Backup rules | telegrive `lib/features/backup/data/backup_rules.dart:16-50` | `GlobMatcher` + planner diferensial; clean-room |
| Upload queue status | CloudGallery `.../UploadQueue.kt:8-30` | Room job + unique WorkManager; clean-room |
| Resume integrity | Telegram-Drive `app/src-tauri/src/resumable_upload.rs:1-47` | sumber file diverifikasi ulang checksum saat resume |
| Ciphertext record mapping | Telegram-Drive `app/src-tauri/src/crypto/envelope/range.rs:5-32` | perluasan Range ke chunk ciphertext, tetap plaintext API |

## Repo wajib lain / akses

Tidak ada repo wajib yang gagal diunduh. UI repositories dari U11 tidak diklon karena B menghindari UI; inventaris UI tidak diperlukan untuk area ini. Referensi tambahan untuk torrent (`frostwire/frostwire-jlibtorrent`) dianalisis lewat rilis/docs, tidak clone/menjalankan biner.

## Gate

- **B-G1:** terpenuhi; 5 repo utama tercatat dengan commit/license/language/stack, per-repo catatan ada di `rea/<repo>.md`, sintesis ada di `rea/SYNTHESIS-B.md`.
- **B-G2:** belum terpenuhi; parser/range dan algoritma murni diuji lewat harness JVM, tetapi fake upload/download end-to-end dan Android Range belum diuji; menunggu A fake + CI.
- **B-G3..G5:** belum terpenuhi; lihat `BACKLOG.md`.
