# REA — tdlibx/td Android wrapper

- **Pinned ref:** `tdlibx/td@77439c09d316e17a55a1e6a490c537084380288a`.
- **License:** root wrapper Apache-2.0 (`LICENSE`); TDLib itself is a separate upstream component/licensing obligation.
- **Inventory:** 3,233 tracked entries, dominated by generated Java `TdApi.java`; README/build, Android wrapper, manifest and selected native artifact inspected. Generated API source is not audited exhaustively.
- **Detailed note:** [`tdlibx/binding.md`](tdlibx/binding.md).

## Findings

Android `Client.java` loads `tdjni`, provides callback-style send/execute and one static receive dispatcher across created clients; incoming events route using native client ID. `[TERVERIFIKASI-KODE]` `libtd/src/main/java/org/drinkless/tdlib/Client.java:15-22,84-129,139-175,178-258`.

Gradle packages `src/main/libs` as JNI libraries; README directs the consumer to compile TDLib from official Android instructions. `[TERVERIFIKASI-KODE]` `libtd/build.gradle:1-18`; `[DARI-DOKUMENTASI]` `README.md:1-30`.

[HASIL-EKSPERIMEN — inspeksi statis artifact, bukan build/runtime] `libtd/src/main/libs/arm64-v8a/libtdjni.so` pada clone pin ini berukuran 21,735,672 byte; SHA-256 `7c1751197b35a64261e3b3f21764874c9ee8795e4b6118c23a74499426c44b91`; `readelf -l` menunjukkan ELF LOAD alignment `0x4000`. Ini hanya satu artifact native, bukan ukuran APK final, bukti ekuivalensi artifact Maven saat ini atau performa runtime.

No application-level auth state machine, memory optimization, measured per-client RAM or Telegram transfer test established. No wrapper/library adopted.