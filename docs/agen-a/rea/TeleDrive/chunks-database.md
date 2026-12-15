# TeleDrive — multipart transfer, storage schema and reports

Referensi: `Mahmud0808/TeleDrive@a1717e1d6cdcdb01f2201c44bd64397fbffc10c4` (Apache-2.0).

## Part policy and persistence

- `TelegramLimits` encodes 512 KiB upload RPC parts × 4,000 regular or 8,000 Premium as its application maximum. A comment calls them server caps, but source comments/tests alone do not independently verify Telegram limits. `shared/src/commonMain/kotlin/com/drdisagree/teledrive/core/telegram/TelegramLimits.kt:3-25`; unit test `shared/src/jvmCommonTest/kotlin/com/drdisagree/teledrive/domain/usecase/ValidateUploadUseCaseTest.kt:59-84`.
- `FileParts.PART_SIZE` is 512 MiB for application split units and names later Telegram documents `<name>.001`, etc. `shared/src/commonMain/kotlin/com/drdisagree/teledrive/core/transfer/FileParts.kt:5-30`.
- `FilePartEntity` stores logical file ID + part index and Telegram chat/message/file IDs, plaintext offset/size and stored size; DAO orders parts and can look up Telegram unique-file ID. `shared/src/commonMain/kotlin/com/drdisagree/teledrive/data/local/entity/FilePartEntity.kt:6-25`; `shared/src/commonMain/kotlin/com/drdisagree/teledrive/data/local/dao/FilePartDao.kt:9-29`.
- `RemoteFileManifest` caption model includes full logical metadata plus part count/index/offset/size. `shared/src/commonMain/kotlin/com/drdisagree/teledrive/data/remote/telegram/RemoteFileManifest.kt:8-43`.
- `PartUploader` writes each slice to a temporary scratch file, optionally encrypts, sends a document with part metadata, persists the returned message/document mapping after completion and removes scratch in a `finally`. `shared/src/jvmCommonMain/kotlin/com/drdisagree/teledrive/core/transfer/PartUploader.kt:65-139,164-186`.
- `PartDownloader` concatenates remote parts in index order, persists whole-part progress and resumes from the prefix length; a half-written part is truncated and downloaded again. `shared/src/jvmCommonMain/kotlin/com/drdisagree/teledrive/core/transfer/PartDownloader.kt:17-71,93-106`.
- Transfer execution gates splitting on account limits, records mappings and can verify resulting remote pieces. `shared/src/jvmCommonMain/kotlin/com/drdisagree/teledrive/core/transfer/TransferExecutor.kt:354-370,389-470,542-571`; `shared/src/jvmCommonMain/kotlin/com/drdisagree/teledrive/core/transfer/UploadVerifier.kt:25-76` checks stored size and samples the first bounded plaintext prefix per piece, not a full-file independent transfer measurement.

## Pacing, encryption and tests

- `TelegramPacer` defines app policy `20` requests/minute with burst `5`, waits all message-creating calls behind an account-level deadline, adds one second above parsed FloodWait and has fallback 5 seconds; `TdLibTelegramClient` retries a parsed rate-limit error after this wait. These are local policies, not Telegram’s independently verified send quota. `shared/src/commonMain/kotlin/com/drdisagree/teledrive/core/telegram/TelegramPacer.kt:9-79`; `android/src/main/java/com/drdisagree/teledrive/core/telegram/TdLibTelegramClient.kt:1289-1309`.
- `StreamCrypto` uses AES-GCM frames of 1 MiB with per-file salt and deterministic frame index nonce; framing and associated data support arithmetic random access. `shared/src/jvmCommonMain/kotlin/com/drdisagree/teledrive/core/crypto/StreamCrypto.kt:12-43,45-65,110-129,189-218`.
- Room v29 exports schema and has a migrations chain. It stores files, folders, transfers, file parts, channels, backup/session records and local crypto state. `shared/src/commonMain/kotlin/com/drdisagree/teledrive/data/local/database/TeleDriveDatabase.kt:34-72`; `shared/src/commonMain/kotlin/com/drdisagree/teledrive/data/local/database/Migrations.kt:10-64` and later migration sections.
- Test source includes large download, encrypted round-trip, part resume/discard and split cancellation. These tests were not executed in this REA. `shared/src/desktopTest/kotlin/com/drdisagree/teledrive/core/transfer/EncryptedUploadRoundTripTest.kt`, `PartDownloaderTest.kt`, `LargeDownloadTest.kt`, `SplitReuploadCancelTest.kt`.

## Reports, not measurements

- Issue #162 reports slow uploads of hundreds of small files; maintainer says TeleDrive intentionally uploads sequentially through one user account and paces to avoid restrictions. This author statement is not independent evidence of Telegram’s actual account-wide limits. [#162](https://github.com/Mahmud0808/TeleDrive/issues/162).
- Issue #121 reports a network interruption stall and lost thumbnail after manual resume; follow-up comments describe sensitivity after a fix. These are reports, not a current reproduction. [#121](https://github.com/Mahmud0808/TeleDrive/issues/121).
- Issue #137 asks for multi-account switching; open in checked issue list. The reviewed adapter is a single `TelegramClient` object; multi-account production support was not confirmed. [#137](https://github.com/Mahmud0808/TeleDrive/issues/137).