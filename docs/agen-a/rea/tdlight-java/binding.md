# TDLight Java — native Java client candidate

Referensi: `tdlight-team/tdlight-java@e1a240e00a03b8867b1fbbb5c326ee6e194b4eae`. Root `LICENSE` is LGPL-3.0 for wrapper; TDLib native component has distinct upstream licensing.

- README documents Java 17–21+ and Linux/Windows/macOS platforms; native classifiers list desktop Linux/Windows/macOS architectures, but no Android classifier is documented in the inspected section. Android support is therefore **unestablished**, not ruled out. `README.md:16-33,135-180`.
- Build uses Maven multi-module wrapper/API, native loader and a client factory. Selected `SimpleTelegramClient` initializes a TDLib client from settings and registers authorization-state handlers for parameters, code/password/QR/email/ready; it provides asynchronous user-level APIs. `tdlight-java/src/main/java/it/tdlight/client/SimpleTelegramClient.java:35-137`; `client/AuthorizationStateWaitTdlibParametersHandler.java`.
- Native library loading and classifier extraction are substantial lifecycle/runtime concerns; the inspected loader targets JVM resources/temp paths rather than demonstrating Android APK packaging. `tdlight-java/src/main/java/it/tdlight/util/NativeLibraryLoader.java` (selective inspection).
- TDLight Java is Java-first, and a direct Kotlin adapter would still need validation of native ABI, Android packaging, runtime size/alignment and licensing.

Review is selective; no Java/Maven build, native classifier download, Android packaging or Telegram login ran. No binding decision/adoption made.