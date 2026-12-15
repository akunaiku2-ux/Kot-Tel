# tdlibx — Android Java wrapper inspection

Referensi: `tdlibx/td@77439c09d316e17a55a1e6a490c537084380288a`. Root wrapper license Apache-2.0 (`LICENSE`); generated/upstream TDLib code must be evaluated under TDLib’s own Boost terms.

- Android module packages JNI libraries from `src/main/libs` and disables automatic `ndk-build`; manifest is a library module. `libtd/build.gradle:1-18`; `libtd/src/main/AndroidManifest.xml`.
- `Client.java` loads `tdjni`; API uses asynchronous callbacks for `send`, synchronous execute for selected requests, and a static response receiver thread that calls `td_receive` for client IDs and routes events. `libtd/src/main/java/org/drinkless/tdlib/Client.java:15-22,84-129,139-175,178-258`.
- README directs consumer to build TDLib using official Android instructions; no reproducible pinned native build or detailed Android memory profile was established in the inspected docs. `README.md:1-30`.
- [HASIL-EKSPERIMEN — inspeksi statis artifact, bukan build/runtime] `libtd/src/main/libs/arm64-v8a/libtdjni.so` pada clone pin ini berukuran 21,735,672 byte; SHA-256 `7c1751197b35a64261e3b3f21764874c9ee8795e4b6118c23a74499426c44b91`; `readelf -l` menunjukkan ELF LOAD alignment `0x4000`. Ini hanya satu artifact/commit, bukan ukuran APK final atau bukti bahwa artifact publik lain identik.

No code copied, no application build, no JNI instrumentation and no Telegram runtime trial.