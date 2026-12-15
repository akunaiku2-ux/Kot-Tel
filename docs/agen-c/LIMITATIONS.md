# Keterbatasan Agen C

## Saat bootstrap (2026-12-15)

- **[HASIL-EKSPERIMEN] Build lokal tidak tersedia:** `java` tidak ada, demikian Gradle/system Android SDK/adb; perintah build Android tidak dijalankan. Lihat `docs/BUILD_FALLBACK.md`; GitHub CI harus menjadi verifikasi pertama.
- **[HASIL-EKSPERIMEN] YAML:** file workflow dan issue forms lolos parse PyYAML. actionlint tidak berhasil diunduh karena koneksi ke host release-assets GitHub berakhir EOF; pemeriksaan sintaks YAML dasar tetap lulus. GitHub Actions akan memeriksa interpretasi workflow.
- **Belum ada kontrak/kode Agen A/B** di branch/main ketika bootstrap dimulai; layar UI aktual dan integrasi belum dilakukan.
- **Belum ada perangkat/emulator arm64 di sandbox**; uji install/launch fisik, instrumentasi native, macrobenchmark, RAM/CPU/baterai, dan soak 24 jam belum dilakukan.
- **Belum tersedia keystore rilis**; hanya skrip alur signing yang disediakan. Workflow membuat artifact unsigned bila secrets tidak lengkap.
- Token/warna/UI belum menjadi definisi desain final; C3 masih backlog.

Keterbatasan diperbarui dengan bukti aktual setelah setiap CI run/release; tidak ada klaim APK berhasil sampai ada artifact terverifikasi.

## Perbaikan release & CI modul A (2026-12-15, lanjutan)

- **[TERVERIFIKASI-LOG CI] Release main dulu selalu gagal sejak bootstrap** karena `android.nonFinalResIds=false` → R8 optimized resource shrinking menolak. Diperbaiki menjadi `true` di PR #12; run push `main` `49535489112` (`56d8d4b`) membuktikan `Main release artifact` HIJAU (APK release unsigned 741.460 byte + SHA256SUMS sebagai artifact). **Belum ada APK release bertanda tangan** sampai secrets signing diisi manusia (lihat NEED-FROM-USER).
- **`:core:testing:testDebugUnitTest`** ditambahkan ke CI atas permintaan A (issue #8); sandbox tidak dapat menjalankannya lokal. Validasi hanya lewat CI.
- **Kontrak A (`contract-v0`) dan B belum ada di `main`** (PR #9 dan #10 masih terbuka); semua layar C4 dibangun di atas fake lokal sampai keduanya di-merge.
