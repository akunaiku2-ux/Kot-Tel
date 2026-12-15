# Telegrive — split, resume, FloodWait and tests

Referensi: `daveragos/telegrive@ff6e448425e2beddd60833458963ae0be01b7d6c` (GPL-3.0). Findings below are source policies; no build, test, device or Telegram experiment was run by Agent A.

## Split policy and message publication

- Source `SplitPolicy` encodes regular 4,000 / Premium 8,000 RPC parts × 512 KiB, and uses 512 MiB as an application split unit for very large files. These values are arithmetic/code assumptions (not independently verified Telegram limits). `lib/features/drive/domain/manifest.dart:809-837`.
- Upload writes a split slice to a temporary file, publishes a first-part full manifest and later-part `PartRecord` captions, records the permanent message on delivery, then advances durable `completedParts`; the temporary slice is deleted after send. It skips already-landed parts from the index/TDLib state except a pending delivery being resumed. `lib/features/transfers/data/transfer_queue.dart:1516-1543,1545-1616,1625-1635`; `lib/features/transfers/data/transfer_queue.dart:1896-1911`.
- The file-level queue is persisted in Drift. Part count and completed count are fields; comments describe replay after process restart. `lib/infrastructure/database/tables.dart:272-304`; `lib/features/transfers/data/transfer_queue.dart:373-383`.
- Split download stitches each remote part in order, updates checkpoint after each complete part, drops TDLib cached copies after append, and discards partial assembled output on cancellation. `lib/features/transfers/data/transfer_queue.dart:1917-2029`.

## Wait and retry policy

- `ChannelMessenger.patiently` retries a FloodWait only if it is no longer than caller-supplied maximum and fewer than three attempts have been made; absent parsed wait falls back to 30 seconds. `TelegramWait` tracks a deadline and allows cancellation for stoppable bulk work. This is application handling, not measurement of TDLib's internal rate policy. `lib/features/drive/data/channel_messenger.dart:237-255`; `lib/features/drive/data/telegram_wait.dart:8-19,38-83`.
- Queue concurrency defaults in code: one copy, two uploads/three downloads (save-memory option lowers to one/two). Transient network retry schedule is 5, 20, 60 seconds; upload FloodWait sets one upload-wide not-before deadline, and download holds are per row. `lib/features/transfers/data/transfer_queue.dart:410-435,1280-1357`.
- Fake tests model a first 429 and prove that the queue waits/continues, that a failed pending message is deleted before retry, and that an upload wait holds following uploads while downloads remain eligible. These are test definitions only; not executed by Agent A. `test/transfer_flood_test.dart:25-53,55-146,317-380`; `test/transfer_policy_test.dart:71-159`.

## Local storage and issues

- Drift `FileParts` records logical ID, part index, Telegram message ID, TDLib file ID and size; queue/DB migrations preserve transfers and indexes. `lib/infrastructure/database/tables.dart:53-69,272-304`; `lib/infrastructure/database/app_database.dart:1353-1391,1446-1465`.
- Issue #7 user reported a bulk import crash at ~250 songs/8 GB cache on Pixel 10 Pro; maintainer says next release staged one file when its upload starts instead of copying all first. Issue #19 reports slow 10,000+ item index rebuild and local cache growth after backup. These are author/user reports, not independent measurements: [#7](https://github.com/daveragos/telegrive/issues/7), [#19](https://github.com/daveragos/telegrive/issues/19).
- The official-looking line in `SplitPolicy` says Telegram “caps” sizes, but this source alone is not independent authority. No empirical Telegram size/account limit is concluded here.