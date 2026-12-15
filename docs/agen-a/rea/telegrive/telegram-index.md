# Telegrive — TDLib client, session and channel index

Referensi: `daveragos/telegrive@ff6e448425e2beddd60833458963ae0be01b7d6c` (GPL-3.0). Tidak ada code/tes yang disalin.

## Client/session boundary

- Flutter/Dart client depends on `handy_tdlib ^2.3.10`; Dart SDK constraint `^3.13.3`, Drift `^2.35.0`, Flutter secure storage `^11.2.0`. `[TERVERIFIKASI-KODE]` `pubspec.yaml:1-29`.
- `TelegramClient` correlates JSON request replies using `@extra`, sends updates to streams and is restartable; the receiver runs blocking `td_receive` in a background isolate. The isolate consumes the process-wide TDLib stream and payloads include `@client_id`; `TdOwnership` uses a Unix socket to coordinate app and worker engines in-process. `lib/infrastructure/telegram/telegram_client.dart:38-52,65-84`; `lib/infrastructure/telegram/td_receiver.dart:10-20,21-72,94-113`; `lib/infrastructure/telegram/td_ownership.dart:7-17,43-89`.
- Auth is user-account phone/code/2FA via TDLib, not a bot-pool login. The stored TDLib database key is 256 bits from `Random.secure`, standard base64 to fit TDLib JSON `bytes`, in Flutter secure storage. `lib/infrastructure/telegram/telegram_client.dart:438-455,475-511`; `lib/infrastructure/telegram/secure_store.dart:37-105`.
- The app sets `databaseDirectory`, `filesDirectory`, database encryption key, and file/chat-info/message DB flags; selected code sets `useSecretChats=false`. These are product configuration choices. `lib/infrastructure/telegram/telegram_client.dart:475-511`.
- Mobile app/worker access is serialized by a Unix-socket ownership protocol; desktop additionally uses a file lock and saved client ID can be adopted. This is lifecycle code, not proof of TDLib thread or process safety on all devices. `lib/infrastructure/telegram/td_ownership.dart:43-89`; `lib/infrastructure/telegram/telegram_client.dart:183-223,295-324`.

## Channel messages as metadata

- Drive manifest is caption JSON; first part carries full logical file metadata, later parts carry `(fileId,index,count,totalSize)`. Unknown caption fields are retained for forward compatibility. `lib/features/drive/domain/manifest.dart:649-697,809-837`.
- `MessageIndexer.entryFor` resolves a delivered TDLib message to a `DriveFiles` row and a `FileParts` row keyed by logical `fileId` and part index, storing Telegram `message.id` and TDLib file id; messages without app captions are adopted with stable `tg<messageId>` IDs. `lib/features/drive/data/message_indexer.dart:63-77,116-183,186-228`.
- Drift schema documents folders/files/parts/transfers and `completedParts`; the local DB is treated as a rebuildable index, while channel messages are the remote source of truth. `lib/infrastructure/database/tables.dart:5-9,53-69,272-304`; `lib/features/drive/data/index_copies.dart:28-42,129-160`.
- Index snapshot is gzip JSON uploaded as one document/caption record, normally copied every three days when dirty and small enough for metered network; restore atomically replaces index then the code says full sync continues behind Home. These are app policies, not Telegram guarantees. `lib/features/drive/data/index_copies.dart:28-57,64-113,129-160`.

## Limits on evidence

All size/rate values are code policy; repository docs/comments do not independently establish Telegram limits. The TDLib build script pins a matching API generation revision but builds four Android ABIs; that packaging is not transferable to this arm64-only project. `tool/build_tdlib_android.sh:16-32`.