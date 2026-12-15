# Limitations Agen A

Status diperbarui: 2026-12-15 UTC. Tahap yang tercakup: A2 REA/A-G1 selesai; A3 Contract v0 + Fake draft.

## Batas bukti REA

- Tidak ada akses/eksperimen independen yang membuktikan Telegram file-size maximum untuk user non-Premium, Premium, atau bot; batas pesan/channel/account, request rate atau FloodWait scope. Nilai di kode/docs/issue/PR repo referensi hanya app policy, dokumentasi upstream atau laporan author/pengguna. Rujuk `docs/agen-a/rea/SYNTHESIS-A.md`.
- Tidak ada live Telegram test, device login, upload/download/range, DC migration, bot provisioning, session recovery, atau TDLib native runtime yang dilakukan.
- Tidak ada build atau test suite dijalankan selama REA. Test sources yang dirujuk adalah definisi tes upstream; tidak membuktikan lulus di lingkungan ini.
- Tidak ada pengukuran per-client TDLib RAM, native library final size/alignment pada APK proyek, APK size, throughput atau battery. Satu pengukuran statis artifact di tdlibx dilaporkan terpisah dan bukan ukuran produk.
- Repo Telegram4J internals hanya diinventaris; behavior dan reliability tidak dinilai.
- Teldrive tidak memiliki root license file di tracked paths pada commit yang diperiksa; hak penggunaan source tidak jelas. Tidak ada source referensi disalin.
- Inventaris path/LOC melaporkan metode dan cakupan pilihan; bukan line coverage dan bukan bukti bahwa seluruh repository sudah diaudit.

## Batas A3 draft

- API dan fakes pada `docs/agen-a/CONTRACTS.md` masih draft pada PR #9, belum masuk `main` atau diberi tag `contract-v0`. B memberi komentar review pada draft head `3ad8ed3` dan menyatakan enam item issue #7 tercakup tanpa contract-change; PR #9 belum memiliki formal GitHub review pada checkpoint terakhir.
- `./gradlew --no-daemon :core:testing:testDebugUnitTest` gagal sebelum build karena `JAVA_HOME` tidak tersedia dan command `java` tidak ada. Tidak ada hasil Kotlin compile atau JUnit lokal.
- CI menjalankan build/test/lint `:app` dan global ktlint/Detekt, tetapi tidak menjalankan `:core:testing:testDebugUnitTest` atau compile task A eksplisit. Model, Security, Sync, Telegram, dan 94 `core:testing` findings telah diperbaiki; `49521788691` menemukan dua `Wrapping`, lalu `49522329864` satu `Indentation`, semuanya dikoreksi. Android CI `49523476188` lulus pada cleanup code head `d58ac5e`; run `49524140160` lulus pada head `8ac293c`. Setelah C PR #6 merge (`88c4942`), run `49532287339` gagal pada konfigurasi karena alias JUnit duplikat; A menyinkronkan base dan menghapus alias duplikat dalam blok A. Rerun `49532693894` lulus pada head `1ff1e21` (debug artifact di-upload; release-artifact job dilewati). Workflow tetap tidak menjalankan `:core:testing:testDebugUnitTest` atau compile task A eksplisit; belum ada hasil compile/JUnit A3. Follow-up issue #8 comment `7733130701` meminta C menambah kedua task A; helper diagnostik telah dihapus.
- Semua `core:testing` fake bersifat in-memory, tidak menjamin transaksi durable, proses ganda, Room migration, network, auth, ataupun server semantics.
- `FakeChunkCryptor` memang menyimpan plaintext sebagai identity transform. Ia **tidak memberikan confidentiality, integrity, atau key protection** dan tidak boleh dipakai production.
- Tidak ada binding Telegram atau skema crypto final; tidak ada kredensial, test account/channel, device/native test, benchmark, APK/RAM measurement, real upload/download, atau runtime FloodWait experiment.

## Batas tahap berikutnya

Batas-batas ini dicatat; jangan menafsirkannya sebagai bukti lulus atau mengatasinya dengan klaim yang tidak diuji. A4 memerlukan test/build coverage eksplisit; eksperimen Telegram nyata hanya memakai akun/channel khusus dan setelah kontrak/binding disetujui.
