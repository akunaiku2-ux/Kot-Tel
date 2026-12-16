# TG Cloud

Aplikasi Android penyimpanan cloud pribadi berbasis Telegram. Kotlin + Jetpack Compose/Material 3 Expressive, serverless, sideload, `arm64-v8a` saja, package `app.tgcloud.drive`, `minSdk 26`. Telegram memakai API ID/hash milik pengguna; proyek ini tidak menyediakan backend, telemetry, atau iklan.

## Struktur modul

- `:app`: Activity tunggal, navigasi dan integrasi UI.
- `:core:*`: kontrak/data/infrastruktur Agen A dan B, serta `:core:designsystem` milik C.
- `:feature:*`: 12 layar utama: onboarding, accounts, drive, filedetail, transfers, backup, torrent, player, channels, cache, sync, settings.
- `:benchmark`: Baseline Profile dan Macrobenchmark (akan diaktifkan di fase hardening).
- `build-logic/`: convention plugins Android/Compose.

Peta kepemilikan dan kontrak ada di [`docs/coordination/README.md`](docs/coordination/README.md) dan `docs/agen-{a,b,c}/`. Ringkasan komposisi aplikasi tersedia di [`docs/agen-c/ARCHITECTURE.md`](docs/agen-c/ARCHITECTURE.md).

## Build

JDK 17+ dan Android SDK API 37 diperlukan. Di root repository:

```bash
./gradlew help
./gradlew :app:assembleDebug
./gradlew check ktlintCheck detekt
./scripts/verify-deps.sh
```

Windows PowerShell memakai `gradlew.bat` dan `scripts/build_release.ps1`. CI memakai Gradle cache resmi; PR hanya membuat APK debug, sedangkan push `main` membuat artefak release. APK release bertanda tangan hanya jika secret signing telah disiapkan. Build lokal perlu keystore eksternal yang tidak masuk repository; lihat `docs/BUILD.md` dan `docs/BUILD_FALLBACK.md`.

## Kolaborasi tiga agen

- Wilayah A: `:core:model`, `common`, `testing`, `database`, `telegram`, `botpool`, `chunk`, `security`, `index`, `sync`.
- Wilayah B: `:core:transfer`, `stream`, `torrent`, `fetch`, `backup`, `cache`.
- Wilayah C: app, desain sistem, fitur, benchmark, Gradle/build-logic, CI, skrip dan `docs/agen-c`.
- Dependency arah: A tidak bergantung pada B/C; B boleh ke A; C boleh ke A/B. Periksa `scripts/verify-deps.sh`.
- `gradle/libs.versions.toml`: bagian bertanda `AGEN-A` / `AGEN-B` hanya boleh ditambah pemiliknya; C mengelola kerangka umum.
- Tidak ada merge langsung ke `main`; perubahan melalui PR kecil dengan prefix `[A]`, `[B]`, atau `[C]`, CI wajib hijau, dan merge squash.

Jangan memasukkan api credentials, keystore, `.env`, atau `local.properties` ke Git. Uji Telegram nyata hanya memakai akun/channel uji; tanpa kredensial, tes fake tetap dijalankan.
