# REA — AKS-Labs/CloudGallery

- **Pinned ref:** `AKS-Labs/CloudGallery@9a55b2f5f253420cbd09f581263020f88bd1e24c`.
- **Stack/inventory:** Android/Kotlin with Compose, Room, WorkManager, Kotlin Telegram Bot library and direct OkHttp Bot API fallback. 221 tracked files; 119 Kotlin / 20,230 LOC; Room 2.8.4, Telegram client catalog 10.0.0, OkHttp 5.3.2, Kotlin 2.2.21. `[TERVERIFIKASI-KODE]` `gradle/libs.versions.toml:1-30,40-80`.
- **License:** GPL-3.0 (`LICENSE:1-20`), with separate notice that some original Whitehole-derived source was Apache-2.0 (`LICENSE-APACHE-2.0.md:2-6`). The applicable file boundaries are not inferred; no source copied.
- **Modules:** [`CloudGallery/telegram-botapi.md`](CloudGallery/telegram-botapi.md), [`CloudGallery/local-data.md`](CloudGallery/local-data.md).

## Telegram/data architecture

The selected code uses a Bot API token to send documents/photos and read file bytes; thread/topic uploads use direct HTTP multipart to `api.telegram.org`. This is explicitly out of scope for adoption under the project’s no-Bot-API-transfer constraint. `[TERVERIFIKASI-KODE]` `app/src/main/java/com/akslabs/cloudgallery/api/BotApi.kt:35-57,111-207,215-242,296-300`.

Room local entities store local photo URI/hash/upload state, remote Bot API `fileId`, message ID, device and topic metadata; `upload_queue` is file-level status/retry state, not a multipart part ledger. `app/src/main/java/com/akslabs/cloudgallery/data/localdb/entities/Photo.kt:13-35`; `app/src/main/java/com/akslabs/cloudgallery/data/localdb/entities/RemotePhoto.kt:15-42`; `app/src/main/java/com/akslabs/cloudgallery/data/localdb/entities/UploadQueue.kt:8-30`; `app/src/main/java/com/akslabs/cloudgallery/data/localdb/dao/UploadQueueDao.kt:14-42`.

`sendFileApi` builds a human-readable caption with device/hash metadata, calls one document upload and records the returned `fileId` and `messageId`. `app/src/main/java/com/akslabs/cloudgallery/utils/Utils.kt:142-238`. Reviewed worker code performs bounded file-level batch concurrency (code constant; PR separately claims three) and 1.5s delay between chunks; these are app policies. `app/src/main/java/com/akslabs/cloudgallery/workers/PeriodicPhotoBackupWorker.kt:102-142,357-362`.

Encrypted preferences use AndroidX `EncryptedSharedPreferences` configured with AES-SIV keys and AES-GCM values; this is not an assessment of current AndroidX maintenance or a substitute for project Keystore design. `app/src/main/java/com/akslabs/cloudgallery/data/localdb/Preferences.kt:69-90,168-180`.

## Quality / reports / scores

Room v10 registers migrations and `fallbackToDestructiveMigration`; `exportSchema=false`. `app/src/main/java/com/akslabs/cloudgallery/data/localdb/WhDatabase.kt:25-62`. SHA-256 helper streams URI content through an 8 KiB buffer; hash is used for local dedup, not a server-verified checksum. `app/src/main/java/com/akslabs/cloudgallery/utils/ContentHasher.kt:14-32`.

`[DARI-DOKUMENTASI — author claims]` PR #28 is closed/not merged and claims three concurrent uploads, a 1.5-second delay, Samsung S24 Ultra testing and thousands of restored photos; these are not independently verified here. PR #26 is merged and describes hash/queue/multi-device work. [#28](https://github.com/AKS-Labs/CloudGallery/pull/28), [#26](https://github.com/AKS-Labs/CloudGallery/pull/26).

Qualitative scores: stability **3**, lightness **3**, complexity **3**, license risk **5** (Room/queue design is understandable; app is narrower than TDLib clients; GPL-3.0 plus additional source notice merits file-level legal review). No code copied. No Bot API call/test, build or device test run by Agent A; no Telegram limit verified.