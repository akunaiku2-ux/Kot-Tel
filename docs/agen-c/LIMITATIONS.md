# Keterbatasan Agen C

## Saat bootstrap (2026-12-15)

- **[HASIL-EKSPERIMEN] Build lokal tidak tersedia:** `java` tidak ada, demikian Gradle/system Android SDK/adb; perintah build Android tidak dijalankan. Lihat `docs/BUILD_FALLBACK.md`; GitHub CI harus menjadi verifikasi pertama.
- **[HASIL-EKSPERIMEN] YAML:** file workflow dan issue forms lolos parse PyYAML. actionlint tidak berhasil diunduh karena koneksi ke host release-assets GitHub berakhir EOF; pemeriksaan sintaks YAML dasar tetap lulus. GitHub Actions akan memeriksa interpretasi workflow.
- **Konteks bootstrap awal:** kontrak/kode Agen A/B belum tersedia saat bootstrap dimulai, sehingga layar UI belum dibuat pada fase itu. Sekarang screen C-owned sudah tersedia, tetapi masih memakai local fakes/sample previews dan belum terintegrasi ke layanan A/B nyata. PR #9 A sudah merged; PR #10 B terakhir terlihat OPEN. Integrasi tetap menunggu review kontrak A/B dan service API yang tersedia.
- **Belum ada perangkat/emulator arm64 di sandbox**; uji install/launch fisik, instrumentasi native, macrobenchmark, RAM/CPU/baterai, dan soak 24 jam belum dilakukan.
- **Belum tersedia keystore rilis**; hanya skrip alur signing yang disediakan. Workflow membuat artifact unsigned bila secrets tidak lengkap.
- Riset C3 dan baseline Design System sudah ada, tetapi token/warna/UI masih menjadi keputusan desain sementara dan belum mendapat persetujuan produk final.

Keterbatasan diperbarui dengan bukti aktual setelah setiap CI run/release; tidak ada klaim APK berhasil sampai ada artifact terverifikasi.

## Perbaikan release & CI modul A (2026-12-15, lanjutan)

- **[TERVERIFIKASI-LOG CI] Release main dulu selalu gagal sejak bootstrap** karena `android.nonFinalResIds=false` → R8 optimized resource shrinking menolak. Diperbaiki menjadi `true` di PR #12; run push `main` `49535489112` (`56d8d4b`) membuktikan `Main release artifact` HIJAU (APK release unsigned 741.460 byte + SHA256SUMS sebagai artifact). **Belum ada APK release bertanda tangan** sampai secrets signing diisi manusia (lihat NEED-FROM-USER).
- **`:core:testing:testDebugUnitTest`** ditambahkan ke CI atas permintaan A (issue #8); sandbox tidak dapat menjalankannya lokal. Validasi hanya lewat CI.
- **Batas integrasi UI:** kontrak A (`contract-v0`) sudah masuk melalui PR #9, tetapi implementasi C belum dipetakan ke kontrak/service yang sudah direview. PR B #10 terakhir terlihat OPEN. Semua data layar tetap local demo; C tidak menghubungkan Telegram nyata, membaca/menulis file atau index, maupun mengaktifkan transfer controls. G3/G4 menunggu kontrak A/B dan services tersedia serta direview.
- **[TERVERIFIKASI-LOG CI] OOM Agen A:** run `49614617150` dilaporkan gagal dengan `OutOfMemoryError: Metaspace` pada `:core:backup:kspDebugKotlin` dan lint; run `49615491012` kembali gagal pada debug check dengan lint stack annotation yang tidak menampilkan root cause lengkap. Unduhan log dari sandbox berakhir EOF. Run terbaru A `49616676753` gagal compile test `RoomPrototypeDatabaseTest.kt:74,76` (A-owned), jadi kegagalan itu berbeda dari OOM.
- **Mitigasi CI C masih menunggu validasi:** perubahan branch C menaikkan metaspace CI-only ke 1280 MiB dan menjalankan full build/tests/ktlint/Detekt serta lint terpisah satu worker; reporter mendapat failed task/root cause diagnostics. Unit tests reporter, shell syntax, dependency-direction check dan whitespace checks lulus lokal; Android build/test tidak dapat dijalankan di sandbox tanpa JDK/SDK. Jangan mengklaim mitigasi berhasil sebelum Actions lulus.
