# Telegram4J — MTProto JVM candidate (limited review)

Referensi: `Telegram4J/Telegram4J@62691820bf9766ec6ff6cd2d11bdda4502101aea` (2023-08-30), Apache-2.0.

- README describes a reactive Java 17 MTProto client and directs users to Maven artifacts; root Gradle config targets Java release 17. `[DARI-DOKUMENTASI]` `README.md:1-75`; `[TERVERIFIKASI-KODE]` `build.gradle.kts:42-55`.
- Repository file inventory shows modules for core, MTProto, generated TL, events, services and client/auth. Their implementation internals were **not read** in this REA, so no claims are made about upload limits, retries, session safety, Android support, memory, or multi-client behavior.
- Issue #19 is a user report that `downloadFile` stops receiving `FilePart` after 30 MiB. It is not independently reproduced. [#19](https://github.com/Telegram4J/Telegram4J/issues/19).
- As of the inspected GitHub issue/PR list, issues #18/#24 and PRs #25/#28/#29 were open. PR #28 and #29 are not download fixes: their titles are secret chats and auth-key padding. [issue list](https://github.com/Telegram4J/Telegram4J/issues); [PR list](https://github.com/Telegram4J/Telegram4J/pulls).

Result: candidate accepted only as a bounded MTProto comparison. It is not a Kotlin library, internals are unread and age/activity warrants a fresh maintenance check before any decision. No code copied.