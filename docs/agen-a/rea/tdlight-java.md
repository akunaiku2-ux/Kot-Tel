# REA — tdlight-team/tdlight-java

- **Pinned ref:** `tdlight-team/tdlight-java@e1a240e00a03b8867b1fbbb5c326ee6e194b4eae`.
- **License:** root LGPL-3.0 for TDLight Java wrapper (`LICENSE:1-25`); TDLib/native classifiers carry separate upstream terms.
- **Inventory:** 135 tracked files; 117 Java / 10,102 LOC. README documents Java 17–21+, Linux/Windows/macOS and native classifier setup; Android support is not in that documented matrix. `[DARI-DOKUMENTASI]` `README.md:16-33,49-106,167-180`.
- **Detailed note:** [`tdlight-java/binding.md`](tdlight-java/binding.md).

Selected `SimpleTelegramClient` creates a native TDLib client, installs handlers for parameters/auth/code/password/QR/ready and manages ready/close futures. `[TERVERIFIKASI-KODE]` `tdlight-java/src/main/java/it/tdlight/client/SimpleTelegramClient.java:35-137`.

Native library loader/classifier code is JVM-oriented and includes resource extraction/workdir behavior; Android integration was not demonstrated or built. `NativeLibraryLoader.java` and selected auth handlers read selectively. No memory/performance/Android claim is verified.

A Java-only/desktop-focused candidate with LGPL obligations; no adoption or code copied.