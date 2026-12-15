# Rencana penyelarasan database dengan master prompt

Status: rencana, bukan implementasi atau persetujuan API. Diperbarui 2026-12-15 UTC.

## Kesenjangan

Master prompt A4/A7 menetapkan Room, ekspor schema, WAL dan FTS; implementasi draft `SQLiteOpenHelper` saat ini bukan Room dan tidak memenuhi persyaratan tersebut. Draft v1 menyimpan file/tombstone; v2 menambahkan metadata akun dan cooldown. Tidak ada app wiring yang diketahui, tetapi jangan menganggap database draft tidak memiliki data pengguna. Jangan menghapus atau menimpa database untuk berpindah implementasi.

## Data versi dan perbandingan awal

Pada 2026-12-15 dokumentasi resmi mencantumkan Room 2.8.5 dan Room 3.0.3 sebagai stabil: [Room 2.x](https://developer.android.com/jetpack/androidx/releases/room) dan [Room 3](https://developer.android.com/jetpack/androidx/releases/room3). Room 3 berganti package, memerlukan `SQLiteDriver`, memakai API berbasis coroutine dan menambahkan FTS5. Room 2.x mempertahankan API `SupportSQLite` dan mendukung Room FTS4. Prototipe in-memory terisolasi memakai Room 2.8.5 + KSP dan FTS4 untuk menguji API yang lebih dekat ke SQLite draft, bukan keputusan final atau perpindahan database. Pilihan akhir belum dibuat: prototipe dan uji migrasi dari database SQLite draft harus membandingkan keselamatan data, kompatibilitas KSP/JDK dan dukungan FTS sebelum app wiring. Tidak memakai destructive migration sebagai jalan pintas. Perbandingan ini berdasarkan dokumentasi, bukan hasil build atau benchmark.

## Langkah implementasi

1. Verifikasi versi Room stabil dan kompatibilitas Kotlin/KSP dari sumber resmi; tambahkan hanya alias milik A pada version catalog dan dependency pada `:core:database`. Jangan mengubah file C. Convention modul sudah menerapkan KSP; verifikasi lewat build, bukan asumsi bahwa Room telah terkonfigurasi.
2. Definisikan database, entity, DAO, indeks, FTS dan konverter yang mencakup schema A7 secara bertahap; ekspor schema Room ke direktori milik A. Pertahankan timestamp seconds+nanos dan tombstone untuk metadata draft, serta larang secrets/session mentah dari catalog.
3. Rancang dan uji jalur migrasi v1 dan v2 SQLite draft ke Room dengan mempertahankan setiap field dan tombstone. Room memvalidasi schema dan identitasnya sendiri: tentukan strategi transisi berdasarkan implementasi Room yang diverifikasi; jangan mengasumsikan bahwa mengganti helper atau menaikkan version sudah cukup. Tidak menggunakan destructive migration.
4. Uji pembukaan database bersih, upgrade dari fixture v1/v2 yang representatif, presisi waktu, FTS, transaksi, kegagalan migrasi dan reopen; gunakan schema ekspor dan `MigrationTestHelper` bila sesuai. Prototipe kini memiliki definisi tes rollback file+FTS dan reopen database terpisah berdampingan dengan catalog draft; keduanya belum dijalankan. Koeksistensi bukan bukti migrasi. Uji upgrade pada perangkat/emulator selain Robolectric sebelum app wiring.
5. Implementasikan `UploadPartLedger` pada penyimpanan yang dituju setelah desain transaksi dan fencing ditetapkan. Uji claim bersaing, stale token/identitas, crash di sekitar send, dan rekonsiliasi tanpa retry prematur. Jangan membangun binding produksi di atas fake.
6. Integrasikan DI/Hilt dan dispatcher I/O secara terpisah setelah desain lifecycle dan tes tersedia. Jalankan task compile/unit test modul database dan testing serta checks terkait; perlu Android SDK/JDK atau CI yang benar-benar menjalankan task tersebut.

## Batas

Tidak ada rilis atau konversi data nyata yang diotorisasi oleh rencana ini. Baru ada prototipe Room/FTS in-memory, bukan schema produksi. Jalur migrasi belum dirancang rinci atau diuji; schema JSON hasil build belum dikomit, dan ledger serta Hilt bindings belum diimplementasikan. CI `49614617150` gagal Metaspace OOM; tes Room belum terbukti. Kontrak A3 tetap draft dan `contract-v0` belum diterbitkan.
