# CloudGallery — Bot API transfer path

Referensi: `AKS-Labs/CloudGallery@9a55b2f5f253420cbd09f581263020f88bd1e24c`. Main license GPL-3.0; repository also includes a Whitehole-derived Apache-2.0 notice. Bot API implementation is **studied, not adopted**.

## API and mapping

- `BotApi` reads a Telegram bot token from encrypted preferences, initializes `kotlin-telegram-bot`, polls updates, and uses Bot API `sendDocument`/`sendPhoto`; topic sends use direct HTTPS `api.telegram.org/bot<token>/sendDocument` multipart HTTP. `app/src/main/java/com/akslabs/cloudgallery/api/BotApi.kt:35-88,111-145,148-207,215-242`.
- App's channel scanning uses `getUpdates` with default limit 100 and indexes `document.fileId`, `messageId`, dates, etc. This is an application path, not a complete arbitrary history scanner. `app/src/main/java/com/akslabs/cloudgallery/api/BotApi.kt:323-367`; `ChannelScanModels.kt` is metadata model.
- `sendFileApi` constructs a caption with device and optional SHA-256 tags, performs one Bot API send, then stores `fileId` as `remoteId` and `messageId` in Room with size/hash/device/topic fields. `app/src/main/java/com/akslabs/cloudgallery/utils/Utils.kt:142-182,188-238`.
- Downloads call `downloadFileBytes` returning `ByteArray?`; the reviewed route does not expose MTProto byte ranges or a custom resumable multipart layer. `app/src/main/java/com/akslabs/cloudgallery/api/BotApi.kt:296-300`.

## Constraints

The implementation depends on Bot API semantics and is explicitly unsuitable as the project’s transfer engine because the master prompt prohibits Bot API transfer. No message/file-size or Bot API rate-limit claim is inferred from these files. No token, API call, or runtime transfer was exercised by Agent A.