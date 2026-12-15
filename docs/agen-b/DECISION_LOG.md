# Log keputusan Agen B

Semua keputusan dapat dibalik; tiap entri memuat konteks, opsi, data, keputusan, cara membalikkan. Tanggal 2026-12-15 UTC kecuali disebut lain.

## 1. Branch kerja: patuhi branch sesi Arena
- **Konteks:** U5 meminta branch `agen-b/<topik>` + PR kecil per topik; platform menetapkan satu branch tetap `arena/2a27d055-kot-tel` dan melarang pindah/membuat branch.
- **Opsi:** (a) buat branch topik lokal dan push; (b) tetap di branch sesi, satu PR per siklus dengan commit `[B]` terpisah per kemampuan, merge squash lalu sinkron `origin/main`.
- **Data:** kebijakan platform mengikat; Agen C sudah memakai pola (b) (`docs/agen-c/DECISION_LOG.md` entri "Branch dan workflow") dan berhasil merge PR #1/#4/#5.
- **Keputusan:** (b). Tidak ada push langsung ke `main`; PR dari branch sesi; `--delete-branch` tidak dipakai.
- **Membalikkan:** bila platform mengizinkan multi-branch, pecah topik berikutnya ke `agen-b/...`.

## 2. Server loopback: Ktor Server CIO 3.6.2
- **Konteks:** B4.2 meminta Ktor CIO (default) atau NanoHTTPD, bandingkan ukuran APK dan stabilitas.
- **Opsi:** Ktor CIO 3.6.2; NanoHTTPD 2.3.1 (rilis terakhir lama, satu kelas, ~50 KB); `java.net.ServerSocket` buatan sendiri (0 dependensi).
- **Data:** [DARI-DOKUMENTASI] Ktor 3.6.2 dirilis 2026-11-25 (ktor.io/docs/releases.html), aktif dirawat, engine CIO berbasis coroutine cocok dengan pembatalan saat klien putus. [TERVERIFIKASI-KODE] `Mahmud0808/TeleDrive` `desktop/.../MediaStreamServer.kt:22-158` memakai `com.sun.net.httpserver` yang TIDAK tersedia di Android; `daveragos/telegrive` `lib/features/player/data/stream_server.dart:41-115` memakai `dart:io HttpServer`, juga tidak tersedia. Keduanya memvalidasi pola: bind 127.0.0.1, port acak, token acak di URL, dukungan Range, satu sumber bersama untuk banyak koneksi.
- **Keputusan:** Ktor CIO dengan dependensi hanya `:core:stream`; byte-range parser dan pemetaan part ditulis sendiri (murni, teruji). NanoHTTPD ditolak karena tidak dirawat aktif; ServerSocket mentah ditolak karena harus menulis parser HTTP/keep-alive/backpressure sendiri (risiko lebih besar dari ukuran Ktor).
- **Ukuran APK:** belum terukur (tidak ada build release di sandbox). Catat di `PERFORMANCE-B.md` setelah CI release menghasilkan APK; jangan mengarang angka.
- **Membalikkan:** bila kontribusi Ktor > anggaran APK, ganti implementasi `LoopbackServer` di belakang antarmuka yang sama dengan NanoHTTPD/ServerSocket tanpa menyentuh API publik.

## 3. Room 2.8.5, bukan Room3 3.0.3
- **Data:** [DARI-DOKUMENTASI] developer.android.com/jetpack/androidx/releases/room: stabil 2.8.5 (2026-09-09); developer.android.com/jetpack/androidx/versions: `room3` 3.0.3 stabil tetapi artefak dan paket BERBEDA (`androidx.room3`). [DARI-DOKUMENTASI] WorkManager 2.12.0 (2026-09-23) masih berbasis `androidx.room`.
- **Keputusan:** `androidx.room:room-*:2.8.5` + KSP `room-compiler`. Tiga DB terpisah milik B: `transfer.db`, `backup.db`, `cache.db`; tidak menyentuh `core.db` milik A.
- **Membalikkan:** migrasi ke room3 hanya setelah seluruh dependensi (WorkManager/Hilt) kompatibel dan CI membuktikannya.

## 4. Versi pustaka B (diverifikasi 2026-12-15)
| Pustaka | Versi | Sumber |
|---|---|---|
| kotlinx-coroutines | 1.11.0 | [DARI-DOKUMENTASI] GitHub `Kotlin/kotlinx.coroutines` release 1.11.0 (2026-05-08) |
| Media3 (exoplayer + datasource) | 1.11.1 | [DARI-DOKUMENTASI] developer.android.com/jetpack/androidx/releases/media3 (2026-11-25); [TERVERIFIKASI-KODE] `Mahmud0808/TeleDrive/gradle/libs.versions.toml:29,110-115` memakai 1.11.1 |
| WorkManager | 2.12.0 | [DARI-DOKUMENTASI] developer.android.com/jetpack/androidx/releases/work (2026-09-23) |
| AndroidX Hilt (hilt-work) | 1.4.0 | [DARI-DOKUMENTASI] developer.android.com/jetpack/androidx/releases/hilt (2026-07-01) |
| Ktor Server CIO | 3.6.2 | [DARI-DOKUMENTASI] ktor.io/docs/releases.html (2026-11-25) |
| OkHttp (+MockWebServer) | 5.5.1 | [DARI-DOKUMENTASI] central.sonatype.com, 2026-10-22; lisensi Apache-2.0 |
| JUnit | 4.13.2 | [DARI-DOKUMENTASI] rilis stabil junit-team/junit4 |
| Coil | 3.7.0 (2026-12-08) | [DARI-DOKUMENTASI] TIDAK dipakai: thumbnail memakai `android.media.ThumbnailUtils` platform untuk menghindari dependensi UI |

- **Koordinasi version catalog:** PR C #6 telah merged ke `main` (`88c4942`) dengan common WorkManager 2.12.0 + AndroidX Hilt Work 1.4.0. Modul B kini memakai alias common WorkManager/Hilt dan JUnit; versi yang dimiliki B tetap di dalam penanda B. Issue #11 ditutup setelah TOML/ref dan rujukan modul diverifikasi.

## 5. FGS `dataSync` + WorkManager sebagai pelanjut
- **Data:** [DARI-DOKUMENTASI] developer.android.com/develop/background-work/services/fgs/timeout: Android 15+ membatasi `dataSync` **6 jam per 24 jam**, memanggil `Service.onTimeout(int,int)`, dan melempar `ForegroundServiceStartNotAllowedException` bila kuota habis. BOOT_COMPLETED tidak boleh memulai FGS `dataSync`. Android 16 memberi kuota pada job yang dimulai dari FGS. [DARI-DOKUMENTASI] Android 14 mewajibkan `android:foregroundServiceType` + `FOREGROUND_SERVICE_DATA_SYNC`.
- **Keputusan:** drain transfer dijalankan sebagai `CoroutineWorker` foreground dengan checkpoint callback ke Room dan retry/backoff WorkManager; ini memberi eksekutor persisten ketika proses/FGS dihentikan. `TransferService`/`TorrentService` hanyalah shell yang tidak menjadi jalur eksekusi aktif saat ini; tidak ada receiver FGS dari BOOT_COMPLETED. Perlu integrasi controller ke service/notification actions sebelum mengklaim aksi notifikasi atau resume paksa saat timeout.
- **Membalikkan:** pindah ke user-initiated data transfer job bila API tersedia luas dan diuji.

## 6. Torrent: pipeline tanpa binding native untuk sementara
- **Data:** [DARI-DOKUMENTASI] `frostwire/frostwire-jlibtorrent` rilis 2.0.15.0 aktif, mendukung arm64-v8a dan 16 KB page size, lisensi libtorrent BSD + binding (periksa tiap artefak). `libtorrent4j` tidak menunjukkan rilis arm64/16 KB setara dalam penelusuran ini. [HIPOTESIS] Artefak `com.frostwire:jlibtorrent-android-arm64:2.0.15.0` perlu diverifikasi ketersediaannya di Maven dan ukuran `.so` sebelum dimasukkan APK.
- **Keputusan:** rilis modul `:core:torrent` dengan antarmuka `TorrentEngine` + pipeline "file selesai → transfer engine → hapus sementara", kebijakan batas ruang/kecepatan/Wi-Fi, dan `TorrentService`; **belum** menyertakan `.so` native. Status jujur: torrent belum bisa mengunduh dari jaringan BitTorrent sampai binding diverifikasi di perangkat arm64. Tidak memalsukan dukungan.
- **Membalikkan:** tambahkan dependensi `jlibtorrent` + `jlibtorrent-android-arm64` di blok katalog B, implementasikan `JlibtorrentEngine`, uji ABI dengan `scripts/verify-apk.sh`, ukur `.so`.

## 7. Kontrak A: menunggu tag v0 meski PR sudah merged
- **Data (2026-12-15 UTC):** PR #9 merged ke `main` pada `58200914`; API/fakes ada di source tree main, namun `contract-v0` tidak ditemukan dan `docs/agen-a/CONTRACTS.md` masih menyebut API draft. Tidak ada formal GitHub review pada PR, meski pemilik repo telah merge. Issue #7 diperbarui untuk meminta A menandai kestabilan/tag. CI PR #10 pernah gagal pada `InMemoryUploadPartLedger.kt:179`; PR C #13 membawa rewrite ke `.map { it.toRecord() }` dan CI `49602488160` pada head `a98a820` lulus, tetapi perubahan belum ada di main.
- **Keputusan:** pertahankan *ports* B (`TransferGateway`, `PartRangeSource`, `DrivePort`, waktu lokal) sampai A memberi tag/stabilitas v0. Jangan menyalin API A ke B, jangan mengubah source A/C, dan jangan mengklaim adaptor end-to-end. Rebase B ke main dilakukan lokal; PR13 mainline fix masih ditunggu.
- **Membalikkan:** setelah tag `contract-v0` terbit atau A mengonfirmasi API stabil, implementasikan adaptor tipis dan ganti fake/ports pada modul B setelah meninjau signature aktual.

## 8. Rekonsiliasi backup menghitung semua path sumber terpisah dari glob
- **Konteks:** scanner backup semula mengembalikan hanya file yang lolos include/exclude, lalu worker memakai daftar itu untuk menghapus entri lama yang tidak terlihat. File yang dikecualikan tetapi masih ada dapat keliru dianggap hilang; source kosong juga tidak pernah menghapus entry karena worker melewati daftar kosong. Query SAF null yang diperlakukan seperti folder kosong berisiko menghapus indeks dari scan parsial.
- **Opsi:** (a) pertahankan daftar filtered dan guard non-empty; (b) catat seluruh path file sumber, hash hanya yang lolos glob, gagalkan scan bila provider tidak memberi cursor/metadata wajib, lalu hapus entry lama per-path setelah seluruh scan dan enqueue berhasil.
- **Data:** pemeriksaan kode lokal pada `BackupTreeScanner`/`BackupScanWorker` menunjukkan `seen` sebelumnya bersumber dari hasil filtered; `deleteNotSeen` menerima daftar bind variabel SQLite dan tidak aman untuk daftar sangat besar. Harness algoritma dapat memverifikasi beda set path, tetapi belum ada SAF provider/device test.
- **Keputusan:** (b). `BackupTreeScanResult` membawa `files` terpilih dan `presentPaths` seluruh file; `BackupPlanner.missingPaths` menghasilkan path stale deterministik; DAO menghapus stale entry satu per satu. Ini mencegah limit bind besar dan mempertahankan file yang glob kecualikan namun masih ada. Kini identifier direktori SAF berulang menggagalkan scan alih-alih dilewati diam-diam, sehingga scan ambigu tidak dapat memicu penghapusan stale.
- **Membalikkan:** bila desain indeks memakai tombstone/scan ID transaksional, pindahkan rekonsiliasi ke satu operasi Room atomik setelah ada tes migrasi dan provider.

## 9. Tolak path relatif SAF duplikat
- **Konteks:** indeks backup memakai `(ruleId, relativePath)` sebagai primary key. Dua dokumen SAF berbeda dapat menampilkan path relatif sama, sehingga scan akan menimpa salah satu fingerprint/URI tanpa identitas unik; rekonsiliasi setelah scan ambigu berisiko menghasilkan indeks yang tidak merepresentasikan tree.
- **Opsi:** (a) terima path duplikat dan biarkan urutan provider menentukan dokumen yang tersimpan; (b) gagalkan scan ketika path relatif dari entri tree berulang.
- **Data:** `BackupTreeScanner` membentuk path dari nama display SAF; DAO menggunakan path itu sebagai kunci entry. Guard siklus ID direktori sudah menggagalkan tree ambigu, dan helper guard bisa diuji tanpa Android.
- **Keputusan:** (b). Guard melihat setiap child file maupun direktori; kegagalan scan mencegah worker menyelesaikan rekonsiliasi stale. Tambahkan unit test pure Kotlin untuk path berulang.
- **Membalikkan:** bila model indeks berubah ke document ID stabil dan memberi representasi path ambigu yang disengaja, hapus guard setelah tes provider membuktikan pemetaan deterministik.

## 10. Izin sistem
- **Data:** [TERVERIFIKASI-KODE] `Mahmud0808/TeleDrive/android/src/main/AndroidManifest.xml:5-22` memakai `POST_NOTIFICATIONS`, `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `MANAGE_EXTERNAL_STORAGE`. [TERVERIFIKASI-KODE] `.../permissions/AllFilesAccess.kt:9-20` memakai `Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION` + `package:` URI; `BatteryOptimization.kt:9-19` memakai `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` dengan fallback ke layar pengaturan.
- **Keputusan:** deklarasikan hanya izin yang dipakai modul B; `READ/WRITE_EXTERNAL_STORAGE` dibatasi `maxSdkVersion=28`/`32`, `MANAGE_EXTERNAL_STORAGE` opsional untuk restore ke path bebas. `SystemRequirements` mengekspos status + Intent + kunci string konsekuensi untuk C. Rincian: `PERMISSIONS.md`.

## 11. Tolak downgrade HTTPS pada setiap hop redirect HTTP fetch
- **Konteks:** `OkHttpLinkFetcher` sebelumnya hanya membandingkan skema URL awal dan URL final. Pada redirect berantai HTTPS → HTTP → HTTPS, URL final tetap HTTPS sehingga validasi awal tidak menangkap hop tidak aman.
- **Keputusan:** bila URL awal HTTPS, validasi seluruh `Response.priorResponse` chain dan tolak jika request pada hop mana pun memakai HTTP. HTTP awal tetap boleh redirect ke HTTPS. Implementasi terisolasi di `FetchResponseValidator`; unit tests synthetic response chain mencakup downgrade-then-upgrade (tolak) dan seluruh hop HTTPS (terima).
- **Bukti/batas:** source review OkHttp response chain + tes ditulis; belum dapat dijalankan karena sandbox tidak memiliki Java/JDK dan CI PR #10 masih gagal compile A-owned `:core:testing` sebelum task B.
- **Membalikkan:** hanya jika aturan keamanan produk secara eksplisit mengizinkan HTTPS request melewati HTTP hop (tidak disarankan).

## 12. Parse Content-Disposition filename parameters without an HTTP parsing dependency
- **Konteks:** `OkHttpLinkFetcher.responseFileName` sebelumnya mengambil substring sesudah `filename=`. Itu tidak mengenali parameter extended `filename*`, dapat menyertakan sisa header saat hanya `filename*` tersedia, dan memotong filename quoted yang mengandung semicolon.
- **Opsi:** (a) pertahankan parsing substring; (b) tambah pustaka parser; (c) implementasikan parser parameter kecil pada modul `:core:fetch`.
- **Data:** modul hanya memerlukan satu header parameter dan sudah menggunakan `safeFileName` untuk sanitasi. Kasus yang ditangani dapat diisolasi dan diuji sebagai fungsi murni tanpa Android/OkHttp.
- **Keputusan:** (c). Pisahkan parameter dengan state quote/escape, pilih `filename*` valid lebih dulu, decode persen sesuai charset yang dideklarasikan dengan decoder strict, fallback ke `filename` biasa bila parameter extended malformed, lalu teruskan hasilnya ke `safeFileName`. Tidak menambah dependency.
- **Bukti/batas:** lima unit test algoritma dan assertion integrasi MockWebServer ditambahkan; belum dijalankan karena sandbox tidak memiliki Java/JDK dan CI B masih berhenti di compile A-owned `:core:testing`.
- **Membalikkan:** ganti parser internal bila proyek mengadopsi pustaka header yang kompatibel Android dan tetap menjaga perilaku prioritas/fallback serta tes adversarial.

## 13. Backup: jangan commit fingerprint sebelum transfer terverifikasi
- **Konteks:** [TERVERIFIKASI-KODE] `BackupScanWorker.scanFile` memanggil `TransferController.enqueueUpload`, lalu langsung menyimpan fingerprint di `backup_entries`. Pemindaian berikutnya mengklasifikasikan file sebagai `UNCHANGED` walau transfer masih queued atau akhirnya gagal; `remoteFileId` tetap null. `TransferGateway.upload` sudah mengembalikan `TransferOutcome.remoteId`, tetapi `TransferControllerImpl.drain` hanya memakai hasil untuk `verify` dan tidak menyimpan/memancarkannya di `JobUi`.
- **Opsi:** (a) tunggu transfer selesai di dalam `BackupScanWorker`, lalu commit fingerprint; (b) simpan pending job ID/fingerprint dan rekonsiliasi saat scan berikutnya, dengan risiko crash di sela enqueue→persist; (c) gabungkan pending state dengan idempotency key transfer yang unik, expose hasil remote ID terverifikasi, dan commit fingerprint hanya setelah state `COMPLETED`.
- **Keputusan:** (c). Ini menghindari menahan worker pemindai selama upload dan memberi recovery setelah proses mati. Satu bagian sudah dipasang di keputusan 14: `remoteId` job disimpan/diterbitkan hanya setelah `verify=true` dengan migrasi Room 1→2. Yang masih diperlukan: key idempotensi deterministik untuk rule/path/destination/fingerprint di `UploadRequest` + constraint unik Room, pending upload state terpisah dari fingerprint committed, serta rekonsiliasi job active/terminal.
- **Batas dan urutan:** jangan klaim backup/restore konsisten sebelum komponen itu dan tes crash/retry ada. Selesaikan integrasi ID outcome di transfer, lalu gunakan job ID/pending fingerprint di backup. Backend upload sungguhan masih tergantung kontrak A stabil; idempotency lokal tidak menggantikan ledger/semantik remote A.
- **Tes wajib:** crash tepat sesudah enqueue sebelum pending persist (key mengembalikan job yang sama), transfer active tidak enqueue duplikat, completed + remote ID mengcommit fingerprint, failed/cancelled/missing di-retry dengan semantik deterministik, file berubah saat pending, migrasi mempertahankan row lama dan remote ID null, restore memakai remote ID terbaru.
- **Membalikkan:** jika transfer controller memberi operasi atomic `enqueueOrGet` dengan result store yang dijamin idempotent dan API berbeda, sederhanakan coordinator sesuai jaminan itu; jangan menghapus tes crash/retry.

## 14. Persist dan publikasikan remote ID hanya setelah verifikasi transfer
- **Konteks:** [TERVERIFIKASI-KODE] `TransferGateway` menghasilkan `TransferOutcome.remoteId`, tetapi controller sebelumnya membuangnya dan `JobUi` tidak dapat menyajikannya. Review juga menemukan `drain()` beralih dari `RUNNING` ke `VERIFYING`, lalu memanggil helper `ensureStillRunning`; helper itu selalu membatalkan job yang sedang diverifikasi sehingga path completion tidak dapat tercapai.
- **Opsi:** (a) tambahkan remote ID hanya ke tampilan memori; (b) persist di Room tetapi transisikan state secara terpisah; (c) persist ID dan state `COMPLETED` dalam satu query terjaga yang hanya cocok untuk state `VERIFYING`, lalu ekspos melalui `JobUi`.
- **Keputusan:** (c). `TransferJobEntity.remoteId` nullable dan migrasi Room 1→2 menambah kolom. Verifikasi yang gagal tidak menyimpan ID; completion memakai `TransferDao.complete`. `ensureStillVerifying` memeriksa state yang benar setelah verifikasi. `JobUi.remoteId` additive dan docs kontrak B diselaraskan.
- **Bukti/batas:** dua tes Robolectric/Room ditambahkan untuk verified success (state + ID) dan verify failure (FAILED tanpa ID). Belum dijalankan karena Java/JDK tidak tersedia; PR #10 run `49628082021` gagal sebelumnya di compile A-owned `:core:testing`.
- **Membalikkan:** jika kontrak transfer B berubah ke result object immutable terpisah, pindahkan field UI ke result tersebut setelah adapter konsumen tersedia. Jangan publikasikan `remoteId` sebelum `verify=true`.
