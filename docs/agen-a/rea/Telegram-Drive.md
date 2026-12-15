# REA — caamer20/Telegram-Drive

- **Pinned ref:** `caamer20/Telegram-Drive@e73f676f09a9e8ad6c406050ecdedb6377057d5`.
- **Stack/inventory:** Tauri/TypeScript frontend with Rust backend, Grammers MTProto/session, SQLite and XChaCha/Argon2-based envelope paths. 844 tracked files; 211 Rust / 110,288 LOC, 175 TS / 19,861 LOC and 134 TSX / 22,977 LOC. `[DARI-DOKUMENTASI]` README describes local-first, own-account MTProto and direct Telegram transfer (`README.md:7-28,73-96`); `[TERVERIFIKASI-KODE]` `app/src-tauri/Cargo.toml:26-38,76-93,113-143`.
- **License:** GPL-3.0 (`LICENSE:1-20`); no source copied.
- **Modules:** [`Telegram-Drive/protocol-auth.md`](Telegram-Drive/protocol-auth.md), [`Telegram-Drive/multipart.md`](Telegram-Drive/multipart.md).

## Identity and local records

Phone/code/2FA and QR login uses Grammers raw MTProto API; selected phone flow accepts user API ID/hash, handles a single DC migration and creates per-account SQLite session storage. `app/src-tauri/src/commands/auth.rs:807-851,853-930,1001-1055`; `app/src-tauri/src/workspace/account.rs:39-104,133-165`. Desktop profiles store paths for Telegram session, shares DB, transfers DB and vault; profile count code caps at five. `[TERVERIFIKASI-KODE]` `app/src-tauri/src/profiles.rs:11-62,109-121,192-213`.

Local workspace tables map folder + Telegram message IDs and store file inventory, sync state, share links, activity, encryption registry; operational durable transfer jobs are in per-profile `transfers.db`. `app/src-tauri/src/db_migrations.rs:6-43,81-120`; `app/src-tauri/src/transfer_engine.rs:53-70`; `app/src-tauri/src/multipart/journal.rs:1-10,75-143`.

## Multipart and resume

TDMP1 stores one logical manifest message plus ordered same-peer slice messages; manifest carries source name, MIME, total size/hash, part indices/message IDs and ciphertext/plain lengths. Code uses app `PART_SIZE=1,900,000,000`, `MAX_PARTS=128`, separate conservative encrypted part maximum. These are product policy, not a verified Telegram limit. `[DARI-DOKUMENTASI]` `Docs/TDMP1_FORMAT.md:1-20,22-47,68-90`; `[TERVERIFIKASI-KODE]` `app/src-tauri/src/multipart.rs:41-46,106-133,164-243`.

Manifest is written last after parts are committed/verified; each journal entry is scoped by owner/peer/ID. An uncertain send is reconciled through an authenticated send response, remote identity/size/hash or a search; it is not blindly repeated. `app/src-tauri/src/multipart/write.rs:364-457,460-518`; `app/src-tauri/src/upload_publication.rs:15-63`; `app/src-tauri/src/multipart/journal.rs:6-10,96-143`.

Range reads map plaintext ranges to intersecting parts, align Telegram reads, verify object/header/slice hashes before releasing bytes, and enforce account/vault checks while awaiting operations. `app/src-tauri/src/multipart/body.rs:76-103,144-187,203-250`; `app/src-tauri/src/multipart/read.rs:85-160,261-377`.

## Flood wait, crypto, tests and reports

FloodWait state is held per active owner; project clamps parsed values to 1–3600 seconds, adds random 10–20% jitter, and defers waits over 300 seconds to durable scheduling. This is implementation policy, not Telegram’s quota/behavior. `app/src-tauri/src/commands/flood.rs:21-35,37-113,125-162`.

TDENC2 envelope code has authenticated chunk/range mapping and key slots; one app crypto stream is independent of Telegram limits. See `crypto/envelope/header.rs`, `encrypt_reader.rs`, `decrypt_reader.rs`, `range.rs`. Selected native-e2e tests and optional Grammers native transport are code fixtures; none were executed here. `app/src-tauri/Cargo.toml:118-143`.

Issue #154 is a user report of FloodWait on a large upload and later correction from the maintainer; #250 is a splitting request rejected by maintainer at that time; #251 describes ordering after retries and test follow-ups. These do not establish actual Telegram limits or universal behavior: [#154](https://github.com/caamer20/Telegram-Drive/issues/154), [#250](https://github.com/caamer20/Telegram-Drive/issues/250), [#251](https://github.com/caamer20/Telegram-Drive/issues/251).

Qualitative scores: stability **3**, lightness **2**, complexity **5**, license risk **5** (extensive recovery/integrity design and test scaffolding; Rust+web/native packaging; intricate journal/profile/multipart/crypto state; GPL-3.0). App README’s 2 GB claim and TDMP1 sizing are project documentation/code policies, not independently verified. No build, runtime, native-e2e or Telegram test.