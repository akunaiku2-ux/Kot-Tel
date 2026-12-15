# REA — Mahmud0808/TeleDrive

- **Pinned ref:** `Mahmud0808/TeleDrive@a1717e1d6cdcdb01f2201c44bd64397fbffc10c4`.
- **Stack/inventory:** Kotlin Multiplatform/Compose app, Android + desktop clients, Room local catalog, TDLib Android binding and TDLight desktop adapter. 1,376 tracked files; 1,116 Kotlin / 81,800 LOC, many UI sources included. Apache-2.0. `[DARI-DOKUMENTASI]` `README.md:7-19,37-45`; `[TERVERIFIKASI-KODE]` version catalog pins TDLib 1.8.56 and TDLight `3.5.5+td.1.8.66` (`gradle/libs.versions.toml:37-40`); platform-specific deps `android/build.gradle.kts:157-167`, `shared/build.gradle.kts:43-61`.
- **Module notes:** [`TeleDrive/telegram-client.md`](TeleDrive/telegram-client.md), [`TeleDrive/chunks-database.md`](TeleDrive/chunks-database.md).

## Authentication / TDLib

Android `TdLibTelegramClient` bridges generated Java TDLib API to coroutines/flows, exposes auth and connection state, creates a TDLib client, maps authorization events and configures separate database/files paths with a database encryption key. `android/src/main/java/com/drdisagree/teledrive/core/telegram/TdLibTelegramClient.kt:47-89,108-139,142-208,210-255`.

Typed auth state covers phone, code, QR, email, password, registration, ready and close. `TelegramClient.kt` also exposes channel management, upload/download events, `requestFileRange`, `readFilePart`, message changes and open/close chat. `shared/src/commonMain/kotlin/com/drdisagree/teledrive/core/telegram/TelegramAuthState.kt:3-40`; `shared/src/commonMain/kotlin/com/drdisagree/teledrive/core/telegram/TelegramClient.kt:8-17,55-82,89-156`.

The current abstraction is one injected `TelegramClient`; issue #137 asks for switching between multiple accounts and is open. It should not be assumed the app already satisfies project multi-account requirements. [#137](https://github.com/Mahmud0808/TeleDrive/issues/137).

## Upload/download and storage

App file limit uses 512 KiB × 4,000/8,000 arithmetic; `FileParts.PART_SIZE` is 512 MiB, chosen in code for interrupted uploads/seek. These are code assumptions, not Telegram-verified caps. `shared/src/commonMain/kotlin/com/drdisagree/teledrive/core/telegram/TelegramLimits.kt:3-25`; `shared/src/commonMain/kotlin/com/drdisagree/teledrive/core/transfer/FileParts.kt:5-41`.

Room `file_parts` persists message/file IDs, part index, plaintext offset/length and stored size. `RemoteFileManifest` caption model stores part count/index/offset/size, name, folder and hash. `shared/src/commonMain/kotlin/com/drdisagree/teledrive/data/local/entity/FilePartEntity.kt:6-25`; `shared/src/commonMain/kotlin/com/drdisagree/teledrive/data/remote/telegram/RemoteFileManifest.kt:8-43`.

Part uploader stages temporary encrypted/plain chunks, posts each with manifest metadata, commits one local part row on delivered message and deletes staging. Part downloader resumes only on whole-part boundaries. `shared/src/jvmCommonMain/kotlin/com/drdisagree/teledrive/core/transfer/PartUploader.kt:65-139,164-186`; `shared/src/jvmCommonMain/kotlin/com/drdisagree/teledrive/core/transfer/PartDownloader.kt:17-71,93-106`; `shared/src/jvmCommonMain/kotlin/com/drdisagree/teledrive/core/transfer/TransferExecutor.kt:354-370,389-470,542-571`.

`TelegramPacer` is a local 20/min, burst-5 policy with account-wide flood deadline and extra second; it does not establish Telegram limits. `shared/src/commonMain/kotlin/com/drdisagree/teledrive/core/telegram/TelegramPacer.kt:9-79`; retry wrapper `android/src/main/java/com/drdisagree/teledrive/core/telegram/TdLibTelegramClient.kt:1289-1309`. App encryption is AES-GCM per 1 MiB framed chunks and Android Keystore wraps small key blobs. `shared/src/jvmCommonMain/kotlin/com/drdisagree/teledrive/core/crypto/StreamCrypto.kt:12-43,54-65,110-129,213-218`; `android/src/main/java/com/drdisagree/teledrive/core/crypto/KeystoreManager.kt:11-57`.

## Tests/reports/scores

Selected unit tests cover part resume, encryption round-trip, part cancellation and size arithmetic; they were not run. `shared/src/desktopTest/kotlin/com/drdisagree/teledrive/core/transfer/PartDownloaderTest.kt`, `EncryptedUploadRoundTripTest.kt`, `SplitReuploadCancelTest.kt`; `shared/src/jvmCommonTest/kotlin/com/drdisagree/teledrive/domain/usecase/ValidateUploadUseCaseTest.kt:59-84`.

Issue #121 reports upload stall after network drop; issue #162 reports small-file upload slowness; those are user/maintainer reports. PR #206 covers parallel download scheduling but its own measurements were not rerun. [#121](https://github.com/Mahmud0808/TeleDrive/issues/121), [#162](https://github.com/Mahmud0808/TeleDrive/issues/162), [#206](https://github.com/Mahmud0808/TeleDrive/pull/206).

Qualitative scores: stability **3**, lightness **2**, complexity **5**, license risk **2** (substantial tested transfer/auth code; TDLib native footprint and multiplatform scope; many modules/cross-platform adapters; Apache-2.0 main license with transitive native licenses still to audit). No build, Android runtime, APK/RAM test or Telegram experiment.