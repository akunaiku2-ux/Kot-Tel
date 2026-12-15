# REA — tgdrive/teldrive

- **Pinned ref:** `tgdrive/teldrive@2e8a57a98a1f87dc9b8501a306a8410b45c3b365`.
- **Project/inventory:** Go Telegram-backed file store with web API/rclone support; tracked inventory 599 files: 289 `.go` / 157,914 LOC, 31 `.sql` / 3,556 LOC, 134 TS/TSX / 46,100 LOC. README describes PostgreSQL + Telegram deployment. `[DARI-DOKUMENTASI]` `README.md:1-18`; `[TERVERIFIKASI-KODE]` `go.mod:1-30`.
- **License:** no root `LICENSE` file in tracked paths at pinned commit; status unclear. No code copied.
- **Detailed section:** [`teldrive-botpool.md`](teldrive-botpool.md). Focus module notes: [`teldrive/botpool.md`](teldrive/botpool.md), [`teldrive/storage-transfer.md`](teldrive/storage-transfer.md).

## Architecture and data path

Server-side Go service with PostgreSQL/sqlc catalog. Accounts authenticate as user via gotd; per-user bot tokens and session state are encrypted in DB. Telegram objects map to file UUID + one or more `file_parts` rows (`channel_id`, `message_id`, part number/sizes/checksum); upload sessions and part leases are separate durable tables. `[TERVERIFIKASI-KODE]` `db/migrations/000001_init.sql:74-120,122-198,203-292`; `internal/secureblob/cipher.go:18-36,51-85`.

An upload request resolves a channel, claims a part lease, validates exact body length/checksum, optionally encrypts as a stream, sends a document through gotd storage, checks returned message and size, then records the durable mapping. Part size defaults to 512 MiB at app layer; low-level uploader uses 512 KiB RPC parts and defaults to four threads, while config sets upload-threads default 8. App part size is not a Telegram limit. `[TERVERIFIKASI-KODE]` `internal/uploads/service.go:24-28,93-157`; `internal/transfer/upload.go:99-160,187-245`; `internal/telegramstore/gotd.go:23-32,93-130`; `internal/config/config.go:58-62`.

Range reads align requested offsets and issue concurrent `upload.getFile` calls; defaults are 1 MiB read chunk / 4 KiB alignment / 4 fetches per stream / 32 buffers. Each retry has a timeout and only selected transient transport failures retry. `[TERVERIFIKASI-KODE]` `internal/telegramstore/gotd.go:23-32,427-438,486-619,623-645`.

## Bot pool / flood handling

Upload bot candidates filter enabled and expired backoff. Least-loaded in-flight connection count wins; round-robin counter rotates ties. Download selection caps the first N enabled bots before backoff filtering, so a bot cooling inside that prefix leaves a gap. Attachment downloads may use all upload-eligible bots. `download-bots=0` uses user account. `[TERVERIFIKASI-KODE]` `db/queries/channels.sql:145-166`; `internal/botgateway/runner.go:169-203,278-314`.

Limiter defaults are 50 ms interval and burst 10, keyed/shared per Telegram account after PR #615; these are local settings, not measured Telegram ceilings. Gotd factory installs a simple floodwait waiter plus a bounded transient retry middleware. Generic bot failure is backed off 30 seconds; recognized revoked token is disabled; a started callback is not repeated on a different bot. `[TERVERIFIKASI-KODE]` `internal/config/config.go:47-52`; `internal/telegramstore/factory.go:123-129,261-283`; `db/queries/channels.sql:249-276`; `internal/botgateway/runner.go:82-127,129-153`.

Bot provisioning is gated before activation and visits one configured page of up to 200 existing channels; newly created channels add all provider bots as admins. Admin rights include change info, post/edit/delete messages, invite users and pin messages. `[TERVERIFIKASI-KODE]` `internal/botgateway/provisioner.go:15-43`; `internal/telegramstore/gotd.go:776-815,896-920`.

## Integrity, tests and reported issues

- Stream encryption uses scrypt-derived keys and 64 KiB secretbox blocks; BLAKE3 tree hash uses 16 MiB blocks. `[TERVERIFIKASI-KODE]` `internal/contentcrypto/cipher.go:18-27,92-106,206-249`; `internal/treehash/hash.go:9-21,23-79,93-103`.
- Selected test source covers bot selection/load/backoff/revocation, gotd range planning, upload idempotency/lease/completion, crypto round-trip and hash. Tests were **not run**. `[TERVERIFIKASI-KODE — test source]` `internal/botgateway/runner_integration_test.go:145-185`; `internal/botgateway/runner_bot_failure_integration_test.go:105-230`; `internal/telegramstore/gotd_range_test.go`; `internal/uploads/service_integration_test.go`; `internal/contentcrypto/cipher_test.go`; `internal/treehash/hash_test.go`.
- `[DARI-DOKUMENTASI — laporan pengguna/maintainer]` #598/#596 report fresh-admin restriction and provisioning stopping after one bot fails; #639 reports cross-DC `FILE_MIGRATE` then a maintainer says a dev fix worked; #645 reports sustained chunk timeouts in one Singapore deployment; #649 contains one user’s 5-minute streaming measurements on a prior version. None is a controlled Telegram limit experiment by Agent A: issues [#598](https://github.com/tgdrive/teldrive/issues/598), [#596](https://github.com/tgdrive/teldrive/issues/596), [#639](https://github.com/tgdrive/teldrive/issues/639), [#645](https://github.com/tgdrive/teldrive/issues/645), [#649](https://github.com/tgdrive/teldrive/issues/649).
- `[DARI-DOKUMENTASI — author claims]` PR #615 includes limiter/selector benchmarks and old-code live baseline, and explicitly says current branch live throughput not yet measured; PR #616 describes revoked-token/backoff tests. They are author-supplied evidence, not rerun here: [#615](https://github.com/tgdrive/teldrive/pull/615), [#616](https://github.com/tgdrive/teldrive/pull/616).

## Qualitative scores (not measurements)

Scale: stability and lightness 1–5 (higher is better); complexity and license risk 1–5 (higher is more costly/risky). No RAM, APK, throughput or Telegram behavior was measured here.

| Stability | Lightness | Complexity | License risk | Basis |
|---:|---:|---:|---:|---|
| 3 | 1 | 5 | 5 | Broad data/transfer implementation and tests exist, but issues report deployment-specific failures; server/PostgreSQL/gotd is not a mobile binding; multi-layer durable workflows; no root license located. |

## Limits / unresolved

No Telegram byte/message/account-rate maximum, Premium vs bot entitlement, TDLib/gotd FloodWait internal behavior, Android runtime support, per-client RAM or live throughput was independently verified. App constants are app policy only. This is research, not a recommendation to copy or adopt Teldrive source.