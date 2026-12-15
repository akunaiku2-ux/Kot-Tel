# REA — td-kmp/tdlib-kmp

- **Pinned ref:** `td-kmp/tdlib-kmp@c0d11947f3d1987316d9087f81eb1fbc378dcd43` (2026-12-09).
- **License:** Boost Software License 1.0 (`LICENSE:1-15`).
- **Inventory:** 104 tracked; 68 Kotlin / 3,033 LOC; 14 `.kts` / 334 LOC. KMP project generates a typed API and distributes native archives.
- **Detailed note:** [`tdlib-kmp/binding.md`](tdlib-kmp/binding.md).

`TdLib` models TDLib JSON API; `AbstractTdClient` creates one client ID and dispatches updates/callbacks; `TdReceiver.of` caches one receiver per `TdLib` and serializes `receive`, routing replies by `@extra` and updates by client ID. `[TERVERIFIKASI-KODE]` `tdlib/src/commonMain/kotlin/io/xbot/tdlib/TdLib.kt:5-36`; `tdlib-client/src/commonMain/kotlin/io/xbot/tdlib/client/AbstractTdClient.kt:14-59`; `tdlib-client/src/commonMain/kotlin/io/xbot/tdlib/client/TdReceiver.kt:30-47,58-96,106-112`.

Source tests cover 50 concurrent requests and receiver failure closure. This is authored test code, not runtime evidence from this session. `tdlib-client/src/commonTest/kotlin/io/xbot/tdlib/client/TdClientTest.kt:82-89`; `tdlib-client/src/commonTest/kotlin/io/xbot/tdlib/client/TdClientFailureTest.kt:12-41`.

Main compatibility concern: Kotlin 2.5 / JDK 21 and Android four ABI assets, versus the project’s Kotlin 2.4.10/JDK 17/arm64-only requirement. `README.md:21-24`; `gradle/libs.versions.toml:1-12`; `build-logic/convention/src/main/kotlin/io/xbot/convention/TdlibPlatform.kt:52-54`. No library adoption, build or artifact measurement.