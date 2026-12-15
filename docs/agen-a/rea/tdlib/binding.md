# Official TDLib — Java/JNI and Android build guidance

Referensi: `tdlib/td@ba53e6aefe05047ca11c476bfad519c5d580e7d5`; root license Boost Software License 1.0 (`LICENSE_1_0.txt:1-15`).

- The official Android example is a CMake/NDK build, compiles TDLib and optional OpenSSL, and can emit Java/JNI, JSON, or JSON-through-Java interfaces; caller may specify Android ABI list. This is upstream documentation, not a built artifact or measured APK. `example/android/README.md:1-34`; `example/android/build-tdlib.sh:3-18,74-90`.
- Java example requires prebuilt JNI bindings and places library/JAR/example output in its own `bin/` layout; it is not itself a prebuilt Android AAR or Kotlin coroutine API. `example/java/README.md:1-47`.
- Official Java `Client` has async callback `send`, static synchronous `execute` only for supported methods, and one static `ResponseReceiver` thread that receives all native client IDs, dispatches update events by client ID and replies by request ID. `[TERVERIFIKASI-KODE]` `example/java/org/drinkless/tdlib/Client.java:83-129,139-175,178-215,218-258`.
- Official example exercises phone/code/email/password/QR authorization states through typed Java API. `example/java/org/drinkless/tdlib/example/Example.java:90-168`.

No Android app was built and no `.so` produced by Agent A from this clone. TDLib schema/API definitions do not prove empirical upload maximums, rate quotas, RAM, FLOOD_WAIT retry semantics or device compatibility.