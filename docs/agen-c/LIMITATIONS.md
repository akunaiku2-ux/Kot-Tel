# Keterbatasan Agen C

## Saat bootstrap (2026-12-15)

- **[HASIL-EKSPERIMEN] Build lokal tidak tersedia:** `java` tidak ada, demikian Gradle/system Android SDK/adb; perintah build Android tidak dijalankan. Lihat `docs/BUILD_FALLBACK.md`; GitHub CI harus menjadi verifikasi pertama.
- **[HASIL-EKSPERIMEN] YAML:** file workflow dan issue forms lolos parse PyYAML. actionlint tidak berhasil diunduh karena koneksi ke host release-assets GitHub berakhir EOF; pemeriksaan sintaks YAML dasar tetap lulus. GitHub Actions akan memeriksa interpretasi workflow.
- **Belum ada kontrak/kode Agen A/B** di branch/main ketika bootstrap dimulai; layar UI aktual dan integrasi belum dilakukan.
- **Belum ada perangkat/emulator arm64 di sandbox**; uji install/launch fisik, instrumentasi native, macrobenchmark, RAM/CPU/baterai, dan soak 24 jam belum dilakukan.
- **Belum tersedia keystore rilis**; hanya skrip alur signing yang disediakan. Workflow membuat artifact unsigned bila secrets tidak lengkap.
- Token/warna/UI belum menjadi definisi desain final; C3 masih backlog.

Keterbatasan diperbarui dengan bukti aktual setelah setiap CI run/release; tidak ada klaim APK berhasil sampai ada artifact terverifikasi.
