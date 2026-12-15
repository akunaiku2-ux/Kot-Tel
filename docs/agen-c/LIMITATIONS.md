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
- **[TERVERIFIKASI-LOG CI] OOM Agen A:** run `49614617150` dilaporkan gagal dengan `OutOfMemoryError: Metaspace` pada `:core:backup:kspDebugKotlin` dan lint; run `49618565838` secara eksplisit menunjukkan OOM dari Android `LintCliClient`, tetapi tidak memaparkan task name. PR #14 head `f2e2bee` run terbaru `49629651338` gagal dengan lint-worker stack; annotation menyebut `AndroidLintWorkAction`, tetapi tidak memperlihatkan root cause/task lengkap, dan hosted job-log download dari sandbox berakhir EOF. OOM eksplisit terakhir tetap `49618565838`. Compile error test pada run `49616676753` terjadi pada head antara dan kemudian dilewati.
- **Mitigasi CI C tervalidasi untuk branch C:** commit `c4e75d4` memberi batas metaspace CI-only 1280 MiB, satu worker untuk full build/tests/ktlint/Detekt dan lint terpisah satu worker; reporter menampilkan failed tasks/root causes. Full C PR run `49629391982` pada head `6ec07c4` lulus build/tests/lint, release-preflight Bash, ABI/zipalign dan APK upload (release dilewati karena PR). Ini tidak menjamin hasil yang sama pada PR #14 sampai A-owned additions diuji dengan patch C; C belum mengubah kode A/B. Android build lokal tetap tidak tersedia karena sandbox tanpa JDK/SDK.
- **Preflight signing:** Bash test menolak key hilang sebelum Gradle dan lulus lokal serta pada CI runs `49627008424` dan `49629391982`. Perubahan PowerShell telah ditambahkan tetapi belum diuji runtime di Windows; sandbox tidak menyediakan `pwsh`.
