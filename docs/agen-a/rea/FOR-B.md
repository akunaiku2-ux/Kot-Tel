# REA handoff for Agent B — transfer/media boundaries

Tanggal: 2026-12-15 UTC. Ini temuan riset A2, bukan kontrak final atau API yang sudah dipublikasikan. Master prompt tetap melarang A bergantung pada modul B.

## Ukuran dan pemetaan part

- Semua angka part yang dibaca adalah pilihan aplikasi atau klaim dokumentasi proyek: TeleDrive/Telegrive membagi file aplikasi 512 MiB; Teldrive API default 512 MiB; Teldrive gotd uploader memakai RPC part 512 KiB; Telegram-Drive memakai slice 1.9B stored bytes dan max 128 untuk TDMP1. Sumber: `TeleDrive@a1717e1d6cdcdb01f2201c44bd64397fbffc10c:shared/src/commonMain/kotlin/com/drdisagree/teledrive/core/transfer/FileParts.kt:5-30`; `telegrive@ff6e448425e2beddd60833458963ae0be01b7d6c:lib/features/drive/domain/manifest.dart:809-837`; `teldrive@2e8a57a98a1f87dc9b8501a306a8410b45c3b365:internal/uploads/service.go:24-28`; `teldrive@2e8a57a98a1f87dc9b8501a306a8410b45c3b365:internal/telegramstore/gotd.go:23-32,93-111`; `Telegram-Drive@e73f676f09a9e8ad6c406050ecdedb6377057d5:app/src-tauri/src/multipart.rs:41-46`; `Telegram-Drive@e73f676f09a9e8ad6c406050ecdedb6377057d5:Docs/TDMP1_FORMAT.md:68-80`.
- **Jangan** menggunakan angka tersebut sebagai batas Telegram terverifikasi. Tidak ada Telegram file/message/account-rate limit independen yang diukur dalam REA ini; lihat [`SYNTHESIS-A.md`](SYNTHESIS-A.md).
- Pisahkan dalam kontrak tiga unit: (1) logical file; (2) storage part visible as Telegram message; (3) library RPC chunk. Part planning sebaiknya menerima `StorageLimits` dari A dan policy profile, bukan menanam asumsi Teldrive/TeleDrive.
- Untuk streaming/range, API harus memetakan plaintext `[offset,length]` ke satu atau lebih `PartSlice` dan carry offset-local; uji dengan part lintas-boundary dan encrypted framing. TeleDrive menyimpan `plainOffset/plainSize`; Telegram-Drive maps range to all intersecting manifest slices. `TeleDrive@a1717e1d6cdcdb01f2201c44bd64397fbffc10c:shared/src/commonMain/kotlin/com/drdisagree/teledrive/data/local/entity/FilePartEntity.kt:15-25`; `Telegram-Drive@e73f676f09a9e8ad6c406050ecdedb6377057d5:app/src-tauri/src/multipart/body.rs:76-103`.

## Durable upload/download

- Transfer B perlu persist `partIndex`, `messageId`, `remoteFileId`, `plainSize/storedSize`, checksum/integrity state dan retry state; jangan menganggap Telegram message ID sama dengan TDLib transient `fileId`. TeleDrive `TeleDrive@a1717e1d6cdcdb01f2201c44bd64397fbffc10c:shared/src/commonMain/kotlin/com/drdisagree/teledrive/data/local/entity/FilePartEntity.kt:15-25`; Teldrive `teldrive@2e8a57a98a1f87dc9b8501a306a8410b45c3b365:db/migrations/000001_init.sql:183-198`; Telegrive `telegrive@ff6e448425e2beddd60833458963ae0be01b7d6c:lib/infrastructure/database/tables.dart:53-69`.
- Resume hanya pada confirmed whole-part boundary, dengan remote reconciliation ketika send outcome uncertain. Telegrive records delivered-message updates before advancing part; Teldrive claims a database part lease before remote upload; Telegram-Drive journals uncertain send receipts. Ini ide desain, bukan code/template untuk diport. `telegrive@ff6e448425e2beddd60833458963ae0be01b7d6c:lib/features/transfers/data/transfer_queue.dart:1525-1635`; `teldrive@2e8a57a98a1f87dc9b8501a306a8410b45c3b365:internal/uploads/service.go:280-345`; `Telegram-Drive@e73f676f09a9e8ad6c406050ecdedb6377057d5:app/src-tauri/src/multipart/write.rs:407-457`.
- Cancellation/flood/network loss harus membedakan: confirmed part, pending send unknown, definite rejection, transient network. Jangan retry file/part pada bot/akun lain setelah callback remote effect mungkin terjadi tanpa idempotency/reconciliation.
- Staging temp files are implementation choice: Telegrive/TeleDrive stage slices to disk and clean after upload; no performance/RAM result was measured. Avoid promising `inputFileGenerated`-style no-disk behavior until binding supports and tests prove it.

## FloodWait / retries

- Expose structured `RateLimit(retryAfter)`/deferred state to B/C and let queue release worker/foreground slot for long cooldown; avoid wrapping a whole large transfer in uninterruptible sleep.
- Telegrive uses caller-bounded wait with at most three app-level tries; Teldrive combines gotd flood middleware with transient transport retries; Telegram-Drive stores per-account flood deadline and defers waits above 300 seconds. All are application policies; do not infer exact Telegram timeout or TDLib’s internal retry behavior. `telegrive@ff6e448425e2beddd60833458963ae0be01b7d6c:lib/features/drive/data/channel_messenger.dart:237-255`; `teldrive@2e8a57a98a1f87dc9b8501a306a8410b45c3b365:internal/telegramstore/factory.go:123-129`; `teldrive@2e8a57a98a1f87dc9b8501a306a8410b45c3b365:internal/telegramstore/retry.go:47-150`; `Telegram-Drive@e73f676f09a9e8ad6c406050ecdedb6377057d5:app/src-tauri/src/commands/flood.rs:76-113,125-162`.
- Tell UI whether work is paused for Telegram, network, local storage, app background state or user action; B owns transfer state/worker and should not leak provider-specific raw errors.

## Evidence gaps / coordination

- `FOR-B` is advisory REA only. It does not alter B-owned files or establish a transfer contract. Contract version and fake semantics remain pending Agent A’s later A3 work.
- No build/test, Telegram credentials or live transfer ran. User issue and PR claims in upstream reports are not independent metrics.