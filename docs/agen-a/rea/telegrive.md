# REA — daveragos/telegrive

- **Pinned ref:** `daveragos/telegrive@ff6e448425e2beddd60833458963ae0be01b7d6c`.
- **Stack/inventory:** Flutter/Dart app with Drift, Riverpod, TDLib via `handy_tdlib`, platform packaging and foreground transfer support. 753 tracked files; 379 Dart / 133,856 LOC. Dependencies include Drift 2.35.0, `handy_tdlib` 2.3.10 and Flutter secure storage. `[TERVERIFIKASI-KODE]` `pubspec.yaml:1-29`.
- **License:** GPL-3.0 in root `LICENSE:1-20`; no source copied.
- **Detailed modules:** [`telegrive/telegram-index.md`](telegrive/telegram-index.md), [`telegrive/transfers-db.md`](telegrive/transfers-db.md).

## Telegram client and local session

The app wraps TDLib JSON requests in `TelegramClient`, tags request/reply pairs with `@extra`, turns everything else into updates, and separates TDLib types from app-facing domain models. A background isolate owns blocking `td_receive`; a Unix-domain socket coordinates app/worker ownership in one process. `[TERVERIFIKASI-KODE]` `lib/infrastructure/telegram/telegram_client.dart:38-52,65-84`; `lib/infrastructure/telegram/td_receiver.dart:10-20,41-72,94-113`; `lib/infrastructure/telegram/td_ownership.dart:7-17,43-89`.

Phone/code/password/email/QR authorization and connection state map into streams; TDLib DB/file directories are separate and the DB encryption key is stored in Flutter secure storage. The checked-in TDLib build helper pins 1.8.36 and OpenSSL SHA, but emits four ABIs; the API source and native library must remain version-matched. `[TERVERIFIKASI-KODE]` `lib/infrastructure/telegram/telegram_client.dart:438-511`; `lib/infrastructure/telegram/secure_store.dart:37-105`; `[DARI-DOKUMENTASI]` `tool/build_tdlib_android.sh:16-32`.

## Channel index and file mapping

File/folder/album manifests live in message captions; first split message is canonical logical metadata, later messages use part records. MessageIndexer maps permanent Telegram message IDs and TDLib file IDs into `DriveFiles`/`FileParts`, and adopts media without manifests using a message-derived ID. `lib/features/drive/domain/manifest.dart:649-697`; `lib/features/drive/data/message_indexer.dart:63-77,116-183,186-228`.

Drift stores local index, part mapping, queue state and migrations. Code comments describe the channel as source of truth; optional compressed index-copy message accelerates new-device opening but a full channel read still reconciles. `lib/infrastructure/database/tables.dart:5-18,53-69,272-304`; `lib/features/drive/data/index_copies.dart:28-42,64-113,129-160`.

## Split / retry policy

`SplitPolicy` encodes 512 KiB RPC part arithmetic, 4,000 regular / 8,000 Premium part counts and a 512 MiB app-level file slice. Treat this as product code policy; its comment is not independent limit evidence. `lib/features/drive/domain/manifest.dart:809-837`.

Transfer queue is persisted, resumes at part index and uses concurrency defaults of two uploads/three downloads (save-memory mode 1/2); network retries use 5/20/60 seconds. FloodWait handling pauses per-download or all uploads for a deadline and adds a one-second margin; `ChannelMessenger.patiently` caps local retry count at three and obeys a caller max wait. `lib/features/transfers/data/transfer_queue.dart:373-435,1230-1305,1329-1357`; `lib/features/drive/data/channel_messenger.dart:237-255`.

Fake tests describe pause, flood wait, pending-message cleanup, split/resume, queue policy and manifest/index behavior. They were not run by Agent A. `test/transfer_flood_test.dart:25-53,317-380`; `test/transfer_policy_test.dart:71-159`; `test/manifest_test.dart`; `test/migration_test.dart`.

## Reports and qualitative scores

Issues #7 and #19 are user reports of bulk import crash and slow 10k+ index/cache growth; maintainer’s #7 comment attributes one crash to copying all picked files before upload. Reports are not agent measurements: [#7](https://github.com/daveragos/telegrive/issues/7), [#19](https://github.com/daveragos/telegrive/issues/19).

Qualitative scores (1–5; stability/lightness higher better; complexity/license risk higher worse): **stability 3**, **lightness 2**, **complexity 4**, **license risk 5** (broad tests/queue design, native TDLib + Flutter packaging, several stateful layers, GPL-3.0). Scores are not benchmarks. No live transfer, Telegram limit, FLOOD_WAIT runtime, RAM or APK measurement was performed.