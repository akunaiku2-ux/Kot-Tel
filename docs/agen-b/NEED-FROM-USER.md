# Butuh dari pengguna (U6.7)

Hanya hal yang tidak mungkin dilakukan agen sendiri. Tidak ada permintaan izin/konfirmasi kerja.

1. **Perangkat fisik arm64-v8a (Android 14/15/16) untuk uji nyata.**
   `adb install -r app/build/outputs/apk/debug/app-debug.apk` lalu jalankan skenario di `tests/integration/agen-b/SCENARIOS.md` (upload kecil → unduh → putar internal/eksternal → seek → force-stop → reboot). Tanpa ini, angka RAM/CPU/baterai dan uji ketahanan 24 jam tidak bisa diklaim.
2. **Kredensial uji Telegram** sebagai GitHub Secrets (bukan nilai di chat): `TG_API_ID`, `TG_API_HASH`, `TG_BOT_TOKENS`, `TG_TEST_CHANNEL`. Hanya akun/bot/channel UJI. Tidak ada tes nyata yang dijalankan; fake end-to-end juga belum tersedia.
3. **Secret signing release** bila ingin APK rilis bertanda tangan: `ANDROID_KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
4. **Keputusan integrasi binding native torrent** bila ingin dukungan BitTorrent penuh: setujui penambahan `com.frostwire:jlibtorrent-android-arm64` (≈13 MB `.so`, 16 KB page size) ke APK; alternatifnya torrent tetap berstatus pipeline-saja (DECISION_LOG #6).
5. **Izin merge repo** hanya bila kebijakan branch menolak merge PR oleh agen: pemilik repo perlu memberi izin merge yang sesuai; status kebijakan belum diverifikasi.
