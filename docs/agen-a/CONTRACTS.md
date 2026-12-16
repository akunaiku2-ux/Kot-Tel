# Agent A — Contract v0 (A3 draft)

Status: 2026-12-15 UTC. This is the A3 public API draft, merged to `main` through PR #9 (`5820091`) without a GitHub review decision; it does not create the `contract-v0` tag. Source-of-truth signatures are the public Kotlin declarations under `core/{model,common,telegram,botpool,chunk,database,security,index,sync}`. `:core:testing` supplies test fakes. A separate A4 draft implementation has started on this branch with `SqliteFileCatalog`, `SqliteTelegramAccountStore`, and `SqliteAccountCooldownStore`; it is not part of the A3 contract guarantee and has not been compile/test validated. No production Telegram, index, encryption, or sync implementation is included.

## Scope and guardrails

- A owns `:core:model`, `:core:common`, `:core:testing`, `:core:database`, `:core:telegram`, `:core:botpool`, `:core:chunk`, `:core:security`, `:core:index`, and `:core:sync`. The public APIs remain independent of B- and C-owned modules.
- The `BotPool` contract manages authenticated **Telegram user-session clients**. Bot API transfer is not permitted or represented by this API.
- No Telegram file-size, account/channel quota, request-rate, or FloodWait threshold is asserted as independently verified. App-part bytes, encryption framing bytes, and Telegram RPC fragmentation are distinct quantities.
- No binding or encryption algorithm is selected. The API is binding-neutral; A4 must separately validate Android packaging, ABI, lifecycle, native size/RAM, license obligations, and the selected implementation.
- Persistent session material, API credentials, phone codes, passwords, and key bytes are not part of repository/index models. Credential arrays remain caller-owned and should be cleared promptly.

## Module contracts

| Module | Contract v0 surface | Boundary |
|---|---|---|
| `:core:model` | Typed IDs, `ByteRange`, checksums, `DriveFile`, `PartIdentity`, account cooldown, upload-ledger state/results | Plaintext and stored sizes are separate `Long` byte counts. `PartKey` is `(fileId, partIndex)`. |
| `:core:common` | `TimeSource`, `CancellationSignal`, `RandomAccessByteSource` | Persist `wallTime()`-based instants; use `monotonicMillis()` only for elapsed time. Reads are bounded and cooperative-cancellation aware. |
| `:core:telegram` | `TelegramClient`, auth states, provider, typed operation failures, `findPart`, `readPartRange`, `optimizeStorage` | One client represents one authenticated account session. `optimizeStorage` is local TDLib/cache cleanup only; it must not delete user documents. |
| `:core:botpool` | `BotPool.acquire`, `BotLease`, typed `Acquired` / `Deferred(resumeAt)` / `NoEligibleAccounts` | Every acquired lease is closed in `finally`. Deferred work owns no lease. |
| `:core:chunk` | `ChunkLayout`, validated/versioned `ChunkManifest`, cancellable plaintext `ChunkReader` | Parts are contiguous and ordered; manifests describe plaintext coverage while each part also stores exact encrypted/stored size. |
| `:core:database` | `TelegramAccountStore`, `FileCatalog`, `AccountCooldownStore`, `UploadPartLedger` | Local persistence remains replaceable; repository calls do not expose Room/SQL types. |
| `:core:security` | Opaque `FileKeyReference`, `FileKeyStore`, `ChunkCryptor`, `EncryptedChunk` | No key bytes escape the key store. A real codec must authenticate every encrypted frame required by a requested range. |
| `:core:index` | Scoped, versioned `DriveIndexSnapshot`, indexed remote part refs, compare-and-set store | Revisions are monotonic; tombstones are distinct from live entries; remote refs are durable message refs, not transient TDLib file IDs. |
| `:core:sync` | `SyncCheckpointStore`, `SyncCoordinator`, typed `SyncResult` | Checkpoints record local/remote revisions and a wall-clock time; conflict and deletion policy remains implementation work. |
| `:core:testing` | In-memory stores, fake Telegram client/pool, fake clock, fake chunk/key services, fake index/sync boundaries | Deterministic contract fixtures only. Nothing in this module is suitable for production. |

## Required semantics

### Time, ranges, and cancellation

- `ByteRange` is half-open `[offsetBytes, endExclusiveBytes)` and rejects negative values or `Long` overflow. Callers validate range bounds against the relevant plaintext or stored source.
- `RandomAccessByteSource.readAt` returns at most the requested count, empty at EOF, and checks cancellation between bounded reads. Callers own and close the source; fakes intentionally cap in-memory content at JVM array size.
- `TimeSource.wallTime()` is for persisted absolute deadlines such as `AccountCooldown.resumeAt`. `monotonicMillis()` must not be persisted because it has no stable epoch.
- Operations that accept `CancellationSignal` must check it at bounded work boundaries; local repository calls should return promptly and propagate cancellation rather than translate it into a retryable transport failure.

### Telegram and bot-pool boundary

- `TelegramClient.sendPart` sends one logical application part. Its `PartIdentity.storedSizeBytes` must match the byte source; TDLib/RPC chunking remains a transport implementation detail.
- Telegram does not provide an idempotency guarantee in this contract. `findPart` is the adapter’s app-level reconciliation lookup for an uncertain outcome; a timeout alone never proves the remote side effect did not happen.
- `readPartRange` addresses stored message bytes. `ChunkReader.readPlaintext` addresses decrypted file offsets; these are not interchangeable ranges.
- Flood waits are represented by an absolute `resumeAt` in `TelegramFailure.FloodWait` and `AccountCooldown`. A pool returns the earliest relevant `Deferred.resumeAt` without holding a lease. Other backoff reasons remain application policy, not claimed Telegram quotas.
- `BotLease.close()` must be idempotent and release active-use accounting even on cancellation/error. A pool implementation may use a deterministic least-leased policy, but this draft does not prescribe account concurrency or a Telegram request rate.
- `optimizeStorage` is best-effort local cache/native storage maintenance. It is not a remote delete operation and must not be presented to the user as deleting Telegram documents.

### Chunk and security boundary

- Each part records `plaintextSizeBytes`, `storedSizeBytes`, `plaintextSha256`, `storedSha256`, and `encryptionVersion`. Stored size includes the codec’s framing/authentication overhead; RPC slices do not change the application part identity.
- `ChunkCryptor.storedSizeFor(n)` returns the exact encoded byte count for a plaintext chunk of `n` bytes for that codec version. No fixed chunk size or Telegram maximum is introduced here.
- `ChunkManifest` validates contiguous plaintext offsets, part order, common file identity/version, and exact file coverage. Empty files have no parts.
- Draft additive A4 API `mapPlaintextRange` maps a bounded half-open file plaintext range to ordered, non-empty part-local plaintext ranges. Empty ranges, including EOF, return no parts; out-of-bounds ranges fail. CI `49608250647` covers the mapper tests; these are not stored-byte or authenticated-frame ranges.
- Draft additive A4 API `planPlaintextParts` lazily yields contiguous plaintext ranges and zero-based indices for a caller-provided positive maximum part size. Empty files yield no parts and part counts beyond the `Int` index range are rejected. This bound does not include encoding overhead or guarantee compliance with Telegram limits; the API is not approved. Planner tests passed in CI `49610082067`.
- Draft additive A4 API `sha256PlaintextRange` hashes a bounded plaintext range with bounded reads and cooperative cancellation. The caller retains ownership of the source and must keep its contents stable. Premature EOF and oversized reads fail; this is neither authentication nor encryption. Standalone JVM JUnit tests passed; Android Gradle/CI validation remains pending.
- Draft additive A4 `BorrowedByteSlice` presents a bounded, part-local view over a caller-owned source without closing it. Closing the slice prevents new reads but does not cancel an in-flight read. The caller keeps the parent open and stable; neither this view nor its boundaries provide authentication or encryption.
- `decryptRange` receives a range local to one part. A production codec must map it to authenticated frames and must not return unauthenticated plaintext. Random-access capability and frame layout are implementation-specific.
- `FileKeyReference` is opaque. A production `FileKeyStore` must bind keys to the file/account lifecycle, support secure deletion/forget semantics, and not serialize raw key bytes into the index.

### Durable part idempotency

`UploadPartLedger` is keyed by `(fileId, partIndex)` and requires exact `PartIdentity` equality. A different digest, size, or encryption version for an existing key is `IdentityConflict` and is never silently overwritten.

Expected state transitions:

```text
(no row | RETRYABLE) -> CLAIMED -> SENDING -> UPLOADED
                                  |             \
                                  |              -> OUTCOME_UNKNOWN
                                  -> OUTCOME_UNKNOWN
CLAIMED --releaseBeforeSend--> RETRYABLE
SENDING/OUTCOME_UNKNOWN --authoritative remote hit--> UPLOADED
SENDING/OUTCOME_UNKNOWN --terminal send + authoritative miss--> RETRYABLE
```

- `claim` is atomic. A live pre-send claim returns `InProgress`; an expired pre-send claim may be fenced by a new token. Every mutation checks both the exact `PartIdentity` and fencing token; a matching part key or token alone cannot mutate the row.
- `markSending` is persisted immediately before the remote operation. Once in `SENDING`, the claim is not released by a local timeout or cancellation; recovery uses `listForReconciliation`, `findPart`, then `markUploaded` or `resolveAbsentAfterReconciliation` only after the original send is terminal.
- `markUploaded` is the only transition that stores a durable Telegram message reference. The message ref includes account, chat, and message IDs; a TDLib transient `fileId` is not a durable substitute.
- `resolveAbsentAfterReconciliation` carries the original fencing token, so a stale lookup cannot reset a newer send attempt. It is called only after the send is terminal and a remote miss is authoritative.
- Cooldown state is per Telegram account and stores `resumeAt` plus a reason. Expired entries may be cleared after comparison with wall time; no numeric default wait is specified.

## Issue #7 (`contract-request`, Agent B)

The requested integration points are represented as follows:

1. Pool / cancellable operation boundary: `app.tgcloud.core.botpool.BotPool` and `BotLease`; range work is `ChunkReader.readPlaintext` plus `TelegramClient.readPartRange`, both cancellation-aware.
2. Per-part readable data and random-access crypto: `RandomAccessByteSource`, `ChunkReader`, and `ChunkCryptor.decryptRange`.
3. Plain/stored byte definitions: `PartIdentity.plaintextSizeBytes` / `storedSizeBytes`, `ChunkCryptor.storedSizeFor`, and `ChunkLayout`.
4. Upload idempotency and cooldown: `UploadPartLedger` and `AccountCooldownStore` with `resumeAt`.
5. TDLib local cache cleanup: `TelegramClient.optimizeStorage`.
6. Shared time source: `:core:common` `TimeSource`.

The request references `docs/agen-b/CONTRACTS.md §8`, but that file and an Agent A inbox are not present in this checkout. This draft implements only the six requirements visible in issue #7 and does not edit Agent B files. B commented on issue #7 after reviewing the draft at head `3ad8ed3`: all six requested items were covered and no `contract-change` was needed. That comment is tied to that draft revision; the current PR still has no formal GitHub reviews. Raise any incompatible need as `contract-change` before `contract-v0` is tagged.

## Fakes and validation boundary

- `FakeTelegramClient` stores sent bytes in memory, uses sequential synthetic message IDs, and offers deterministic range reads; it does not simulate a real Telegram server or guarantee protocol behavior.
- `FakeBotPool` selects the least-leased fake client whose auth state is `Ready`, with a stable account-id tie-break, and returns typed cooldown deadlines; this is test behavior, not a Telegram scheduling recommendation.
- `FakeChunkCryptor` is an **identity codec with no confidentiality, integrity, or key protection**. `InMemoryFileKeyStore` stores only synthetic handles. They must never be wired into production.
- In-memory DB/index/sync stores validate the contract surface but do not prove transactional durability, multi-process safety, Room migrations, or cross-device conflict behavior. Standalone threaded JUnit tests cover racing fake ledger claims, expired-claim fencing and post-send reconciliation; they are not evidence for a durable ledger. The draft SQLite adapters persist file metadata/tombstones, non-secret account metadata, and account cooldowns; only the v1→v2 migration is defined. Upload ledger, other stores, app wiring, and tests remain incomplete/unverified.
- Contract tests live under `core/testing/src/test`. Local Gradle execution is not available in this sandbox unless JDK/Android SDK is supplied. CI invokes app assemble/unit/lint tasks plus global ktlint/Detekt scans, but does not invoke `:core:testing:testDebugUnitTest` or explicit A module compile tasks. PR checks `49490330661` and `49491013921` failed in `:core:botpool:detekt` with five issues; `49491821126` failed with three. A temporary diagnostic helper exposed three `detekt.FunctionSignature` findings in `BotPool.acquire` on run `49493143809`; BotPool Detekt passed in `49493616652`. The latter failed in `:core:chunk:detekt` with six `ClassSignature`/`FunctionSignature` whitespace findings in `ChunkLayout` and `ChunkReader.readPlaintext`; both declarations are now one line. Temporary annotations on run `49497395355` identified four `FunctionSignature` whitespace findings on `RandomAccessByteSource.readAt` and two unnecessary explicit `Unit` returns; those were fixed. Run `49498388362` annotations identified Database signature/KDoc findings; those are fixed. Run `49499027363` failed in Index with seven issues; annotations `49499588958` identified two `ClassSignature` whitespace findings and a KDoc declaration-spacing issue, now fixed. Run `49500082670` passed through Index and failed in `:core:model:detekt` with ten issues. Annotations on `49500537443` identified `ClassSignature` whitespace findings on `ByteRange` and `PartKey` (not `TelegramMessageRef`), plus four KDoc declaration-spacing gaps in `UploadPartClaimResult`; these were fixed. Rerun `49501192525` exposed 120-column KtLint violations after `TelegramMessageRef` was mistakenly collapsed; multiline formatting has been restored. `ByteRange`/`PartKey` remain compact and the KDoc gaps remain fixed. Run `49502378984` passed Model, then failed in Security with four issues. Annotations on `49502985062` identified a `ClassSignature` formatting issue in `EncryptedChunk` and a malformed duplicate `: Unit: Unit` return type in `FileKeyStore.delete`; the constructor is compacted and the return type corrected. The temporary helper is removed; rerun `49503583533` passed Security, then failed in Sync with three issues. Annotations on `49504139643` identified three `FunctionSignature` whitespace findings in `SyncCoordinator.synchronize`; the signature is now compacted to one line and the temporary helper removed. Rerun `49504728995` passed Sync then failed in `:core:telegram:detekt` with 17 findings. Run `49505258678` surfaced ten `SpacingBetweenDeclarationsWithComments` annotations in the nested auth/failure types; blank lines are now added between documented members. The consolidated annotation on run `49518779081` exposed seven remaining findings: `TelegramOperationException` class-signature layout (including supertype newline) and `TelegramClientProvider.open` function-signature whitespace. Both declarations are now formatted as Detekt requires. Run `49519395701` passed Telegram and failed in `:core:testing:detekt` with 94 findings; The grouped diagnostics from run `49520734293` exposed all 94 `:core:testing:detekt` findings: signature formatting, unnecessary explicit `Unit`, when-condition spacing, import ordering, wrapping, and `TooManyFunctions` on the fake Telegram client. The 94 findings were corrected; rerun `49521788691` reduced `:core:testing:detekt` to two `Wrapping` findings on the multiline `when` condition in `InMemoryUploadPartLedger`, corrected with line breaks after the opening and before the closing parenthesis. Rerun `49522329864` reduced the module to one `Indentation` finding on that closing parenthesis; its indent is now adjusted to the reported level. Android CI run `49522831152` passed on `e395968`; after removing the temporary Detekt helpers, cleanup-head run `49523476188` also passed on `d58ac5e` (configured build/test/lint, APK ABI/zip, and upload checks). Documentation PR head `8ac293c` passed run `49524140160`. After C PR #6 merged to `main` at `88c4942`, run `49532287339` failed at configuration because the merge combined duplicate JUnit aliases; A synced the base and removed its duplicate A-owned alias. Rerun `49532693894` passed on head `1ff1e21` with debug artifact upload; the release-artifact job was skipped. These workflows do not invoke `:core:testing:testDebugUnitTest` or explicit A module compile tasks, so no A3 compile or unit-test pass is claimed.

## Next gate

A3 remains a draft-only contract/fake phase. B has commented that the draft at head `3ad8ed3` covers the six requested items, and PR #9 has merged without a GitHub review decision. Implementation may proceed on the active branch from this draft per the user's instruction; this does not imply API approval. The SQLite file/account/cooldown stores plus v1→v2 migration are the current A4 slice and remain unverified. Cross-agent API review and any `contract-v0` tag remain separate gates. This draft does **not** authorize a live Telegram experiment or select a binding/crypto scheme.
