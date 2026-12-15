# REA — Telegram4J

- **Pinned ref:** `Telegram4J/Telegram4J@62691820bf9766ec6ff6cd2d11bdda4502101aea` (2023-08-30).
- **License:** Apache-2.0 (`LICENSE`).
- **Inventory:** 338 tracked; 322 Java / 48,584 LOC. Build config compiles to Java 17 and uses Reactor/Netty BOMs. `[TERVERIFIKASI-KODE]` `build.gradle.kts:32-55`; `[DARI-DOKUMENTASI]` `README.md:1-75`.
- **Detailed note:** [`Telegram4J/binding.md`](Telegram4J/binding.md).

README advertises reactive Java MTProto client. For the present REA only README/license/build metadata, tracked-source inventory and GitHub issue/PR list were reviewed; **Telegram4J implementation internals are unread**. It is not represented as a vetted implementation or Android/Kotlin candidate.

Issue #19 is a user report that `downloadFile` stopped receiving `FilePart` after 30 MiB. Issue #16 is an open “missing security checks” report; PRs #25/#28/#29 were open in the checked list. These are repository reports/status, not independently reproduced by Agent A: [#19](https://github.com/Telegram4J/Telegram4J/issues/19), [#16](https://github.com/Telegram4J/Telegram4J/issues/16), [PR list](https://github.com/Telegram4J/Telegram4J/pulls).

Qualitative scores (1–5; stability/lightness high is better; complexity/license risk high is worse): stability **2**, lightness **3**, complexity **5**, license risk **1**. Confidence is low because internals are not read; apparent licensing permissiveness does not address maintenance/Android compatibility. No code copied, tests/build/runtime/Telegram calls not run.