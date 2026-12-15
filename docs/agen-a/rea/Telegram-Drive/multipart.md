# Telegram-Drive — multipart manifest, journal, resume and range reads

Referensi: `caamer20/Telegram-Drive@e73f676f09a9e8ad6c406050ecdedb6377057d5` (GPL-3.0). This report is descriptive only; no code copied.

## Single-message resumable uploads

- `resumable_upload.rs` implements 512 KiB `SaveBigFilePart` parts, four concurrent workers, records confirmed part count and SHA-256 prefix, and says the client-side checkpoint is revalidated against the unchanged source. It sets a 12-hour session-age policy based on a code comment about Telegram discarding unfinished parts; this is project policy/author documentation, **not verified Telegram behavior**. `app/src-tauri/src/resumable_upload.rs:1-47,49-103,130-153`.
- Checkpoints are persisted through the account-scoped workspace `Store`; upload sessions are keyed by destination/source/variant, and failed or stale uploads can restart. `app/src-tauri/src/resumable_upload.rs:228-296,409-453` (selected); full control flow reviewed selectively.

## TDMP1 logical files

- Multipart schema stores one manifest document plus ordered file-slice documents in the same account/peer. Logical metadata comes only from the manifest; slice names are random UUID-based `.partNNNN.tdpart`/`.tdenc`, manifest `.tdpart.json`/`.tdenc`; exact captions identify reserved objects. `[DARI-DOKUMENTASI]` `Docs/TDMP1_FORMAT.md:1-20`.
- Source constants: `PART_SIZE=1,900,000,000` stored bytes, `ENCRYPTED_PART_SIZE=1,899,905,404`, max 128 parts; manifest cap 65,536 bytes and protected cap 131,156. These are frozen app policy constants, not actual Telegram max-size evidence. `[TERVERIFIKASI-KODE]` `app/src-tauri/src/multipart.rs:41-46`; manifest structural checks cover contiguous indices, per-part sizes/IDs/digests and encryption headers at `app/src-tauri/src/multipart.rs:106-133,164-243`.
- Manifest is published last after slice identities and sizes are verified. `app/src-tauri/src/multipart/write/local.rs:340-402` builds each object; `app/src-tauri/src/multipart/write.rs:460-518` verifies each slice then transmits/records manifest. Uncertain sends are reconciled using a durable receipt, not blindly resent; message/document IDs are tied to publication reply and checked against the remote peer. `app/src-tauri/src/upload_publication.rs:15-29,35-63`; `app/src-tauri/src/multipart/write.rs:364-457`.
- Per-profile `transfers.db` contains `transfer_multipart_parts(owner,peer,id,value)`. Journal access revalidates account ownership before and after DB use. `app/src-tauri/src/multipart/journal.rs:1-10,75-94,96-143`.
- Read path validates manifest, checks same peer/document identities and actual remote sizes, maps requested ranges to parts, authenticates protected envelopes, and verifies block/hash evidence. `[TERVERIFIKASI-KODE]` `app/src-tauri/src/multipart/read.rs:1-33,85-160,261-320,325-377`; `app/src-tauri/src/multipart/body.rs:76-103,144-187,203-250`.

## Flood-wait/backoff

- App has an account-scoped flood deadline, adds random 10–20% jitter after parsed wait, and defers long waits (>300 seconds) to its durable transfer scheduler rather than occupying a worker slot. This is local scheduling policy; it does not establish Telegram’s rate thresholds or whether the server internally retries. `app/src-tauri/src/commands/flood.rs:21-35,37-113`; `app/src-tauri/src/commands/flood.rs:125-162`.
- `PacedSink` applies the app bandwidth manager before each `SaveBigFilePart`; that is separate from FloodWait handling. `app/src-tauri/src/resumable_upload.rs:61-75,78-103`.
- Issue #154 is a user report of `FLOOD_PREMIUM_WAIT` during a ~1.95 GB upload, with later comment correcting that the issue was rate-limiting. It is not a verified max-size result. [#154](https://github.com/caamer20/Telegram-Drive/issues/154).
- Issue #250 requested auto splitting above alleged 2/4 GB thresholds; maintainer rejected it at that time as a workaround/risk of API bans. It is an issue discussion, not independent proof of the quoted Telegram limits. [#250](https://github.com/caamer20/Telegram-Drive/issues/250).
- Issue #251 contains queue-order reports around retries/network interruption and author comments about later releases; not a controlled measurement. [#251](https://github.com/caamer20/Telegram-Drive/issues/251).