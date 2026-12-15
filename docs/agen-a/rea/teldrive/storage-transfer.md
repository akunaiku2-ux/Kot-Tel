# Teldrive — schema, durable upload, range download

Referensi: `tgdrive/teldrive@2e8a57a98a1f87dc9b8501a306a8410b45c3b365`.

## Persisted file and upload shape

- PostgreSQL schema has `bots` (encrypted token/session, enabled, consecutive failure, error and retry time), `channels` (per-user, selected, health), `files`, `file_parts`, `upload_sessions`, and `upload_parts`. Stored message mapping is `(channel_id,message_id)`; a file’s logical ID is UUID and every part has `part_no`, plaintext/stored sizes, checksum/salt, state, lease token/expiry. `[TERVERIFIKASI-KODE]` `db/migrations/000001_init.sql:74-120,122-198,203-292`.
- Upload API default app part size is 512 MiB (512×1024×1024), app session TTL seven days, part lease one minute; caller-supplied positive part sizes are accepted. This is an app chunking policy, not a Telegram max. `internal/uploads/service.go:24-28,93-157`.
- The Telegram storage adapter’s low-level RPC part size is 512 KiB, upload worker default four; config may set `upload-threads` default 8. Range download code uses 1 MiB plan chunks aligned to 4 KiB, four concurrent fetches, 32 buffers, 30-second request timeout and three attempts by defaults. These are implementation constants/settings, not measured server limits. `internal/telegramstore/gotd.go:23-32,93-130,427-438,486-526,623-645`; `internal/config/config.go:58-62`.
- Pipeline claims a durable part lease, renews it during a long upload, reads exactly expected plaintext, optionally encrypts, streams to Telegram, verifies returned channel/message/size, hashes content, then stores message mapping and checksum under the lease. Duplicate stored part requests are idempotently returned only when size/checksum match. `internal/transfer/upload.go:38-64,99-160,187-245`; `internal/uploads/service.go:265-345,364-415`.
- `upload_parts` lease and state transitions are guarded by SQL conditions; completion validates all part numbers and total plain size before publishing. `db/queries/uploads.sql:116-177`; `internal/uploads/service.go:749-815`.
- Download models sparse byte ranges over ordered Telegram message parts, lazily fetches missing metadata, and hands ranges through a durable downloader. The account/channel/message mapping is kept separately from raw TDLib file handles. `internal/transfer/download.go:27-80,100-181,183-220`; `db/migrations/000001_init.sql:183-201`.

## Integrity and encryption

- Content encryption derives a 32-byte data key and name key with scrypt `(N=16384,r=8,p=1)`. File content is framed in 64 KiB blocks using NaCl `secretbox`, a random 24-byte nonce prefix incremented per block; filename key uses AES. `internal/contentcrypto/cipher.go:18-27,59-106,116-168,206-249`.
- Tree hash is BLAKE3 over 16 MiB blocks, then a BLAKE3 over concatenated block digests. This is app integrity metadata, not Telegram validation. `internal/treehash/hash.go:9-21,23-62,65-103`.
- Bot/session field encryption uses XChaCha20-Poly1305 with purpose as associated data; the data-encryption key is supplied by Teldrive configuration, so this is not equivalent to Android Keystore. `internal/secureblob/cipher.go:18-36,51-85`; `internal/config/config.go:70-73`.

## Quality evidence

- Test files exist for retry middleware, account rate limiting, download range planning, bot selection/backoff, upload lease/idempotency/completion, encryption round-trip and tree hash. They were read selectively, not executed here: `internal/telegramstore/{retry_test.go,factory_test.go,gotd_range_test.go}`, `internal/botgateway/{runner_integration_test.go,runner_bot_failure_integration_test.go}`, `internal/uploads/{service_test.go,service_integration_test.go}`, `internal/contentcrypto/cipher_test.go`, `internal/treehash/hash_test.go`.
- `internal/telegramstore/migrating_pool.go` constructs target-DC pools after `FILE_MIGRATE`/`STATS_MIGRATE`; this shows handling in current code, but does not establish live behavior or complete redirect coverage. `internal/telegramstore/migrating_pool.go:24-65`.

## Boundary / license

Teldrive is a server-side Go/PostgreSQL HTTP service requiring a Telegram account (`README.md:1-18`). No root `LICENSE` file appears in the tracked tree at the pinned commit; rights are unclear, so no code is copied. Repository-wide inventory is in `COVERAGE.md`.