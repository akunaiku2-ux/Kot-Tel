# Teldrive bot-pool REA — deep report

Tanggal: 2026-12-15 UTC. Referensi tetap: `tgdrive/teldrive@2e8a57a98a1f87dc9b8501a306a8410b45c3b365`. Scope A2: bot selection per upload/download, provisioning, per-account pacing, FloodWait/retry, session/token security, file part transfer, evidence from selected tests/issues/PRs. **Ini review source + laporan upstream; bukan eksperimen Telegram. Tidak ada kode yang disalin.**

## Ringkasan eksekutif

Teldrive adalah backend server Go/PostgreSQL yang memakai gotd/MTProto; bukan Android app/binding. Kontribusi ide terkuat untuk Agent A adalah: (1) jadikan pemilihan bot operasi-aware dan beban-aware; (2) buat cooldown bot durable dan singkirkan token revoked secara eksplisit; (3) simpan session/token terpisah dan terenkripsi; (4) persist part lease agar dua worker tidak menulis part yang sama; (5) simpan mapping logical part ke `(channel_id,message_id)`; (6) pisahkan app slice size dari RPC upload piece size; (7) treat retry aman berdasarkan idempotency, bukan retry membabi buta. Ini ide desain saja—**jangan menyalin kode**, dan layanan server/PostgreSQL Teldrive tidak sesuai arsitektur serverless Android proyek ini.

Angka yang dibaca—512 MiB app part, 512 KiB RPC part, 4/8 uploader threads, 20 requests/s config policy, 30-second bot backoff—adalah source configuration/policy. Tidak ada satu pun yang memverifikasi Telegram’s maximum file size, channel send rate, per-bot quota, atau runtime FloodWait behavior.

## Inventaris / lisensi / runtime model

- README menyebut Telegram-backed storage, HTTP API, web UI dan rclone integration; deployment memerlukan PostgreSQL serta Telegram account. `[DARI-DOKUMENTASI]` `README.md:1-18`.
- Commit memuat 599 tracked files; 289 Go / 157,914 LOC, 31 SQL / 3,556 LOC, 134 TS/TSX / 46,100 LOC (`git ls-files` + LOC per tracked text file). Go module pins gotd `v0.166.1`, Go `1.26.4`; `[TERVERIFIKASI-KODE]` `go.mod:1-35`.
- Root license file tidak ditemukan dalam tracked tree pada pin ini. License status unclear; no copying. Third-party library licenses would require separate audit before using dependencies/binaries.
- `Factory` makes short-lived gotd clients per operation and can keep pooled download clients warm; Telegram session and API token are separate DB values encrypted under purpose-bound keys. `internal/telegramstore/factory.go:209-223,329-395,404-447`; `internal/botgateway/runner.go:218-263`; `internal/botgateway/telethon_session.go:30-65`; `internal/secureblob/cipher.go:18-36,51-85`.

## Pool selection details

### Candidate eligibility

The work unit reaching `UploadAwareRunner.Run` is selected at the storage operation boundary. `transfer.Pipeline.UploadPart` calls `storage.Upload` for one `UploadPartRequest` carrying `PartNo`; that upload call in turn enters the runner. Thus a multi-part file may be assigned per uploaded part/work request, not once per whole logical file. `[TERVERIFIKASI-KODE]` `internal/transfer/upload.go:84-99,128-145,187-200`; `internal/telegramstore/gotd.go:93-111`.

- Upload eligible query: per-user `enabled` rows with `retry_after IS NULL OR retry_after <= now()`, ordered by bot ID. Download query selects first `download_bots` enabled rows in ID order, then filters cooldown. Thus a cooling bot among first N leaves a gap, rather than pulling bot N+1; this is explicit SQL comment and query shape. `[TERVERIFIKASI-KODE]` `db/queries/channels.sql:145-166`.
- Download `download-bots=0` returns the authenticated user fallback; attachment downloads use upload-eligible bots instead. `[TERVERIFIKASI-KODE]` `internal/config/config.go:58-65`; `internal/botgateway/runner.go:175-203`.

### Load selection / tie rotation

- `botLoad.acquire` rotates its scan start using the operation’s selector counter, then chooses minimum in-flight connection count and reserves the requested connection weight. Counts are process-local and keyed by bot ID; idle warm clients do not count. `[TERVERIFIKASI-KODE]` `internal/botgateway/runner.go:278-314`.
- Rotation counter can be memory or DB; default config is memory. The SQL counter is per-user and operation. `[TERVERIFIKASI-KODE]` `internal/botgateway/runner.go:50-72`; `internal/botgateway/selector.go:13-48`; `db/queries/channels.sql:168-181`.
- The leased download-pool API selects an account per download session and holds connection load until session close; one warm client is keyed per `(userID,accountID)`, idle entries reaped after five minutes. `[TERVERIFIKASI-KODE]` `internal/telegramstore/download_pool.go:15-45,96-155,157-200,212-248`.

### Failure handling and safety around side effects

- Before the worker callback starts, revoked token errors disable the bot and retry next eligible bot. If callback has started, no bot switch/replay occurs because Telegram may already have accepted side effects. `[TERVERIFIKASI-KODE]` `internal/botgateway/runner.go:82-112,115-153`.
- Revocation is distinguished from stale session: stored bot session is loaded first; when unauthorized, encrypted bot token is decrypted and bot-auth flow is attempted again. `ACCESS_TOKEN_INVALID/EXPIRED` are treated as revoked; other upload errors back off, as do download connect/login failures before callback. `[TERVERIFIKASI-KODE]` `internal/botgateway/runner.go:218-263`; `internal/botgateway/runner.go:129-153`; `db/queries/channels.sql:259-276`.
- SQL `MarkBotFailure` sets retry time +30 seconds and increments consecutive failures; successful upload clears it; revoked-token updates disable bot and clear retry timestamp. `[TERVERIFIKASI-KODE]` `db/queries/channels.sql:249-276`.
- There is no generic application replay of an in-flight upload after callback start. This is a useful idempotency/uncertain-send lesson; exact end-to-end retry safety depends on the upload/session/receipt path, not just this runner.

## FloodWait / request retry / account rate

- Factory config has per-account limiter, `RateInterval=50ms`, burst 10 by default; Factory maps limiter by Telegram account ID so separate bot IDs do not share local limiter, while all clients/connections for one account do. `[TERVERIFIKASI-KODE]` `internal/config/config.go:47-52`; `internal/telegramstore/factory.go:59-72,261-283`.
- That corresponds to configured local request pacing around 20 req/s steady-state plus burst allowance. It is not a Telegram-verified send-message limit and may not match any one RPC’s quota.
- Middleware chain installs `floodwait.NewSimpleWaiter()` and retry middleware. Retry middleware covers named transient transport errors/string fragments, starts with 500 ms doubling to 10 s, bounded by `MaxRetries`; it refuses `channels.createChannel` retries because the RPC has no random ID/idempotency token. `[TERVERIFIKASI-KODE]` `internal/telegramstore/factory.go:105-129`; `internal/telegramstore/retry.go:17-34,47-98,120-150`.
- `[DARI-DOKUMENTASI — PR author statement]` Historical PR #615 notes the prior shared server limiter’s default 20 req/s (50 ms, burst 10), and includes fake-invoker throughput benchmarks plus a live baseline on old code. PR explicitly says the new code’s live throughput was not measured; its figures are not this agent’s experiments. [#615](https://github.com/tgdrive/teldrive/pull/615).
- `[DARI-DOKUMENTASI — PR author statement]` PR #589 described historical stream FloodWait behavior as unbounded wait/retry with all bots still receiving new work; proposed standby routing, but the PR is closed/not merged. It states real Telegram flood waits were not tested. Do not treat it as current code or verified Telegram behavior. [#589](https://github.com/tgdrive/teldrive/pull/589).

## Bot provisioning / channel pool

- Bot token is verified from BotFather token through gotd. Token is encrypted with `bot-token` purpose; session stored as Telethon StringSession-compatible encrypted `bot-session`. `[TERVERIFIKASI-KODE]` `internal/bots/service.go:97-129,191-224`; `internal/botgateway/telethon_session.go:30-65`; `internal/secureblob/cipher.go:51-85`.
- Existing-channel provision reads a single first-page `ListChannels(PageSize:200)` and invites the bot to each returned channel, with no pagination loop in that method. `[TERVERIFIKASI-KODE]` `internal/botgateway/provisioner.go:15-43`.
- Newly created channel is broadcast and each configured upload bot is passed to `setBotAdmin`; required rights include edit/delete/invite/pin as well as post/change-info. If bot provisioning errors, creation path tries to delete the channel. `[TERVERIFIKASI-KODE]` `internal/telegramstore/gotd.go:776-819,896-920`.
- Rollover is app policy based on `ChannelPartLimit` (default 500,000 stored messages/parts) and creates a new selected channel under transaction-scoped advisory lock. This is not a Telegram channel message limit. `[TERVERIFIKASI-KODE]` `internal/config/config.go:63-67`; `internal/channels/service.go:67-118,121-199,233-245`.
- Channel discovery uses gotd dialogs batch size 100, filters broadcast channels where user is creator or can add admins; channel enumeration is not a Telegram quota statement. `[TERVERIFIKASI-KODE]` `internal/telegramstore/account.go:45-85`.

## Parts, metadata and download surface

- API-level default part size 512 MiB; DB stores expected part size and per-part channel/message IDs, sizes, checksum/salt and lease. Exact shape validation rejects off-size non-final parts and requires contiguous completed parts on finalize. `[TERVERIFIKASI-KODE]` `internal/uploads/service.go:24-28,131-157,749-815`; `db/migrations/000001_init.sql:183-198,203-292`.
- Gotd uploader sends every stored application part through uploader `WithPartSize(512*1024)` with configured thread count and publishes document message; returned document size must equal stored size. `[TERVERIFIKASI-KODE]` `internal/telegramstore/gotd.go:23-32,93-142`.
- Download range reader aligns offsets to 4 KiB; planned read chunk max is 1 MiB, parallel range count 4, three attempts with 30-second per-request timeout. `FILE_REFERENCE_EXPIRED` triggers refresh of location within source logic. `[TERVERIFIKASI-KODE]` `internal/telegramstore/gotd.go:23-32,427-438,486-619,623-645`.
- This split between 512 MiB application part and 512 KiB upload RPC part is the core transfer design observation; neither size is evidence of Telegram’s actual max.

## Upstream issues / author statements

| Source | What it reports | Evidence class / limitation |
|---|---|---|
| Issue #598 | User/maintainer report of `FRESH_CHANGE_ADMINS_FORBIDDEN` during fresh session/channel admin edits and provisioning attempts expiring. | `[DARI-DOKUMENTASI]` issue text; not reproduced by Agent A. [#598](https://github.com/tgdrive/teldrive/issues/598) |
| Issue #596 | User report that a failed bot in multi-bot provisioning prevented later bots from being set up in historical v2. | `[DARI-DOKUMENTASI]`; historical code version in issue body differs from pinned commit. [#596](https://github.com/tgdrive/teldrive/issues/596) |
| Issue #639 | User report of `FILE_MIGRATE` download errors after v1-to-v2 migration; maintainer/another user says dev build worked. | `[DARI-DOKUMENTASI]` only; no current runtime test. [#639](https://github.com/tgdrive/teldrive/issues/639) |
| Issue #645 | User reports large reads timing out in one Singapore deployment even with bots and altered parallel/buffer values. | `[DARI-DOKUMENTASI]` report, not generalizable; issue closed. [#645](https://github.com/tgdrive/teldrive/issues/645) |
| PR #616 | Maintainer describes disabling revoked tokens and 30-second backoff for selected failures; PR contains integration test source. | `[DARI-DOKUMENTASI]` author account; test code inspected, not executed here. [#616](https://github.com/tgdrive/teldrive/pull/616) |
| PR #615 | Maintainer explains per-account limit and least-loaded bot selection, benchmarks and a live old-code baseline. Explicitly no live measurement of the PR branch. | `[DARI-DOKUMENTASI]` author statements; not Agent A measurement. [#615](https://github.com/tgdrive/teldrive/pull/615) |

## Design ideas for Agent A (not code reuse)

1. Separate **eligibility/cooldown** from selection and model `retryAfter` as explicit typed state; avoid one counter conflating a revoked token and a transient network failure.
2. Track load per in-flight operation/part and reserve/release it with structured cancellation; explicitly decide whether observed load may cross process boundaries.
3. Keep per-account retry/cooldown state, with a strong policy distinction between requests that may have reached Telegram and those safe to replay.
4. Persist per-part claim token, remote message identity and completed status transactionally; reconcile uncertain sends before resending.
5. Make bot provisioning a first-class lifecycle (pending → verified → channel-ready → enabled) and avoid silently granting broader rights than needed. Teldrive currently requests broad admin rights; do not copy that permission set by default.
6. Avoid Teldrive's server-specific assumption/configuration as Android policy. Any pool size, request pacing or part size in TG Cloud must be conservative app defaults until measured on test credentials and supported by independent Telegram documentation.

## Explicitly unknown / unverified

No independent official Telegram documentation was retrievable in this environment and no account/bot/device runtime experiment was permitted. Therefore the following remain **unverified**: regular/Premium/bot single-document limits; max part count/bytes accepted; messages-per-channel/account rate; global vs per-account FloodWait scope; gotd/TdLib retry interaction; max safe concurrent bots; upload/download throughput; effects of adding multiple bot accounts; memory per client. Do not promote source constants, comments, PR benchmarks, or user issue logs to verified Telegram limits.