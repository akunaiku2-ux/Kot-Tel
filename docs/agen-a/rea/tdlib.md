# REA — tdlib/td official library

- **Pinned ref:** `tdlib/td@ba53e6aefe05047ca11c476bfad519c5d580e7d5`.
- **License:** Boost Software License 1.0 (`LICENSE_1_0.txt:1-15`).
- **Inventory:** 1,717 tracked entries; official repository includes C++ core, schema generator, Java/JSON examples and Android native-build scripts. Selected Java API is 4 tracked Java files (sample/application layer), not the generated schema at large.
- **Detailed note:** [`tdlib/binding.md`](tdlib/binding.md).

## Findings

Official Java example is asynchronous callback-based: request `send` registers a result handler, response receiver runs one thread and dispatches update events by native client ID and request replies by query ID. `[TERVERIFIKASI-KODE]` `example/java/org/drinkless/tdlib/Client.java:83-129,139-175,178-215,218-258`.

Android instructions require native toolchain, CMake/NDK and OpenSSL build/package; API notes allow Java/JNI, JSON or JSONJava interface and let the builder pick ABI list. `[DARI-DOKUMENTASI]` `example/android/README.md:1-34`; `example/android/build-tdlib.sh:3-18,74-90`. Android binaries were not built in this REA.

The official example uses `SetTdlibParameters` and states phone, code, email, QR and password states in sample flow. It is a Java sample rather than a Kotlin binding or a low-memory/multi-account adapter. `example/java/org/drinkless/tdlib/example/Example.java:90-168`.

No upload-size/API request limit, Telegram rate quota, FloodWait delivery semantics, Android APK size, RAM or multi-client runtime properties are inferred from sample source. No dependency selected.