# Limitations Agen A

Status diperbarui: 2026-12-15 UTC. A2 REA/A-G1 selesai; A3 Contract v0 + Fake masih draft; A4 dimulai dengan SQLite metadata stores terbatas yang belum divalidasi.

## Batas bukti REA

- Tidak ada akses/eksperimen independen yang membuktikan Telegram file-size maximum untuk user non-Premium, Premium, atau bot; batas pesan/channel/account, request rate atau FloodWait scope. Nilai di kode/docs/issue/PR repo referensi hanya app policy, dokumentasi upstream atau laporan author/pengguna. Rujuk `docs/agen-a/rea/SYNTHESIS-A.md`.
- Tidak ada live Telegram test, device login, upload/download/range, DC migration, bot provisioning, session recovery, atau TDLib native runtime yang dilakukan.
- Tidak ada build atau test suite dijalankan selama REA. Test sources yang dirujuk adalah definisi tes upstream; tidak membuktikan lulus di lingkungan ini.
- Tidak ada pengukuran per-client TDLib RAM, native library final size/alignment pada APK proyek, APK size, throughput atau battery. Satu pengukuran statis artifact di tdlibx dilaporkan terpisah dan bukan ukuran produk.
- Repo Telegram4J internals hanya diinventaris; behavior dan reliability tidak dinilai.
- Teldrive tidak memiliki root license file di tracked paths pada commit yang diperiksa; hak penggunaan source tidak jelas. Tidak ada source referensi disalin.
- Inventaris path/LOC melaporkan metode dan cakupan pilihan; bukan line coverage dan bukan bukti bahwa seluruh repository sudah diaudit.

## Batas A3 draft

- API dan fakes pada `docs/agen-a/CONTRACTS.md` di-merge melalui PR #9 ke `main` (`5820091`) sebagai draft, tanpa review decision dan belum diberi tag `contract-v0`. B memberi komentar review pada draft head `3ad8ed3` dan menyatakan enam item issue #7 tercakup tanpa contract-change; PR #9 tidak memiliki review decision pada pemeriksaan terakhir.
- Secara bawaan sandbox tidak memiliki `java`/`JAVA_HOME` atau Android SDK; percobaan Gradle sebelumnya gagal sebelum build. Toolchain sementara via PyPI/npm menjalankan Kotlin/JDK/JUnit standalone untuk 11 tes chunk dan 14 tes `core:testing` (`VALIDASI-JVM.md`), tetapi bukan build Android Gradle, tes Room, atau validasi perangkat.
- Historis sebelum PR C #12: CI menjalankan build/test/lint `:app` dan global ktlint/Detekt, tetapi tidak menjalankan `:core:testing:testDebugUnitTest` atau compile task A eksplisit. Model, Security, Sync, Telegram, dan 94 `core:testing` findings telah diperbaiki; `49521788691` menemukan dua `Wrapping`, lalu `49522329864` satu `Indentation`, semuanya dikoreksi. Android CI `49523476188` lulus pada cleanup code head `d58ac5e`; run `49524140160` lulus pada head `8ac293c`. Setelah C PR #6 merge (`88c4942`), run `49532287339` gagal pada konfigurasi karena alias JUnit duplikat; A menyinkronkan base dan menghapus alias duplikat dalam blok A. Rerun `49532693894` lulus pada head `1ff1e21` (debug artifact di-upload; release-artifact job dilewati); run `49533098703` pada committed head `e482191` lulus untuk `Debug build, tests, lint` dan melewati `Main release artifact`. Keduanya mendahului perubahan working tree A4 saat ini. Pada checkpoint itu workflow belum menjalankan `:core:testing:testDebugUnitTest`; kini CI `49607732424` telah lulus tes testing/chunk/database dengan SDK 35. Follow-up issue #8 comment `7733130701` meminta C menambah kedua task A; helper diagnostik telah dihapus.
- Semua `core:testing` fake bersifat in-memory, tidak menjamin transaksi durable, proses ganda, Room migration, network, auth, ataupun server semantics.
- `FakeChunkCryptor` memang menyimpan plaintext sebagai identity transform. Ia **tidak memberikan confidentiality, integrity, atau key protection** dan tidak boleh dipakai production.
- Tidak ada binding Telegram atau skema crypto final; tidak ada kredensial, test account/channel, device/native test, benchmark, APK/RAM measurement, real upload/download, atau runtime FloodWait experiment.

## Batas A4 awal

- Inspeksi modul `:core:database` menemukan hanya kontrak repository dan dependency `:core:model`; repo tidak memiliki Room/SQLite implementation, entities, atau DAOs. Slice pertama menggunakan Android platform `SQLiteOpenHelper` tanpa dependency baru, tetapi hanya mengimplementasikan `FileCatalog`.
- Schema SQLite bersama berada pada versi 2; migrasi v1→v2 hanya menambah tabel account dan cooldown, menjaga file catalog lama. Migrasi versi lain belum tersedia. Belum ada adapter upload ledger, app DI/wiring, multi-process validation, atau ledger transaction/concurrency test.
- SQLite calls sinkron di dalam fungsi `suspend`; caller wajib memakai background dispatcher. Main-thread policy belum ditegakkan pada adapter.
- Robolectric tests file, account, cooldown, dan migrasi v1→v2 lulus CI `49607732424` pada SDK 35. JDK lokal tidak tersedia; tes SDK 37 dan device belum dilakukan.
- Tes `FakeBotPool` untuk auth state `Ready` lulus pada CI `49607732424`; ini bukan validasi pool produksi.

## Batas tahap berikutnya

Batas-batas ini dicatat; jangan menafsirkannya sebagai bukti lulus atau mengatasinya dengan klaim yang tidak diuji. Lanjutkan A4 terbatas dari kontrak draft sesuai arahan pengguna, sementara review/merge API PR #9 tetap terpisah; eksperimen Telegram nyata hanya memakai akun/channel khusus dan setelah keputusan binding/akses yang sesuai. Jangan menandai API disetujui atau membuat tag `contract-v0` tanpa bukti/arahannya.
