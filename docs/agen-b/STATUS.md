# Status Agen B — Mesin Transfer & Media

Terakhir diperbarui: 2026-12-15 UTC. ID: `b`. Branch: `arena/2a27d055-kot-tel` (branch sesi Arena; nama branch tetap).

## Posisi

- B-G1 (REA/desain) selesai. Kerangka implementasi B untuk enam modul dan algoritma MVP tersedia; B-G2..G5 belum tercapai.
- Branch sesi berbasis `origin/main` `4a9b432`. Issue #7 (kontrak A), #8 (cakupan CI/report Detekt C), dan #11 (penyelarasan versi WorkManager/Hilt) terbuka sebagai permintaan koordinasi. HEAD lokal `83c8ea1` berada di atas `origin/arena/2a27d055-kot-tel` `8511534`; dua upaya push (HTTPS default dan HTTP/1.1) gagal dengan TLS handshake GnuTLS non-properly terminated, bukan error autentikasi. Commit lokal belum tersinkron ke remote.
- Lima repositori referensi dan commit/licence dicatat di `rea/COVERAGE.md`; seluruh implementasi B ditulis ulang dan tidak menyalin kode referensi.
- Draf kontrak A v0 dan fake ada di PR #9, belum merge. B terakhir meninjau signature pada head `915ef6e`; PR kini telah maju ke `6bf81b7`; CI `49528575259` lulus debug build, tests/lint, ABI checks, dan debug artifact upload (release dilewati). API belum ada di `origin/main`; B memakai port lokal dan gateway/range masih placeholder.
- Tooling sementara: JDK 21 + Kotlin 2.4.10 + ktlint 2.0.0 di `/tmp`; bukan bagian repo.

## Bukti yang dijalankan

- Harness JVM murni (`tests/integration/agen-b/AlgorithmChecks.kt`) dikompilasi dan dijalankan; output: `AGENT-B-ALGORITHM-CHECKS-PASS: transfer, range, cache, backup, fetch, torrent; exhaustive small part ranges`.
- ktlint 2.0.0 memeriksa keenam tree `src/**/*.kt` serta `tests/integration/agen-b/AlgorithmChecks.kt`; exit 0. Repo `.editorconfig` masih memuat nilai `ktlint_code_style=official` yang diperingatkan ktlint; lint tetap memakai default resmi.
- `:core:transfer` menyediakan Hilt `@HiltWorker` + scheduler WorkManager dengan constraint jaringan dan exponential retry. PR C #6 memasang `HiltWorkerFactory`, tetapi app belum bergantung pada modul transfer/backup untuk aggregate bindings; follow-up diminta di issue #8.
- CI PR #10 yang memakai workflow `main` lama **gagal** pada `:core:backup:detekt`: run awal `49492641637` melaporkan 233 issues; run perubahan kode `49528397528` pada HEAD `b0b076e`, run docs-only `49528947118` pada `f3ae44a`, dan run HEAD sesi `1f17e42` (`49529500577`) semuanya melaporkan 244 issues. Task assemble berhenti sebelum kode Android terkompilasi. Check annotation hanya memberi jumlah, unduhan artifact Actions berakhir EOF, dan wrapper lokal gagal mengunduh Gradle 9.9.4 karena SSL handshake EOF. C menanggapi dengan PR #6 yang menambah build/test enam modul, Hilt WorkerFactory, dan report Detekt; head PR #6 (`d1f51b7`) lulus pada CI `49496791865`, PR masih terbuka sehingga workflow/report belum masuk ke basis PR #10.
- Pemeriksaan tambahan untuk guard path duplikat: `./scripts/verify-deps.sh` lulus (31 mapped modules), `git diff --check` lulus, dan source-wiring assertions Python lulus. Untuk stream, test suite dan harness kini memiliki kasus Range file kosong, multi-range/overshoot, offset maksimum yang valid, serta overflow stride; source assertions lulus, tetapi Kotlin test/harness belum dijalankan pada sesi ini.
- Ini **bukan** bukti compile/test Android. Gradle/Android SDK tidak tersedia lokal dan CI belum mencapai compile keenam modul B.

## Status integrasi/kejujuran

- Transfer persisten, kebijakan network/cooldown/retry, HTTP fetcher, loopback/Media3 bridge, cache, SAF scanner/backup scheduling, dan torrent policy tersedia sebagai implementasi awal.
- Transfer gateway gagal eksplisit sampai kontrak A v0 tersedia. `PartRangeSource` juga placeholder, sehingga stream belum dapat membaca file sungguhan. OkHttp fetcher belum tersambung ke gateway, jadi jalur `FETCH` queue belum bekerja end-to-end; ledger job_parts belum dipakai untuk resume idempoten per-part.
- Backup mengambil persistable SAF tree permission, menerapkan include/exclude glob sebelum hash, dan menjadwalkan scan. Rekonsiliasi kini membedakan berkas yang ada di sumber dari berkas yang dipilih glob, mempertahankan entri yang dikecualikan, serta menangani scan kosong tanpa query yang tidak lengkap dan menggagalkan scan bila ID direktori berulang atau path relatif ambigu; remote/versioning tetap belum tuntas dan fingerprint dicatat setelah enqueue, bukan setelah transfer sukses. Riwayat run yang gagal kini menyimpan penghitung added/changed/deleted yang telah terantre/dihapus tanpa mencampur semua pekerjaan antre ke kolom added. Pemulihan/retensi remote belum dapat diklaim end-to-end.
- Foreground worker transfer membuat notification channel, tetapi service shells transfer/torrent belum diluncurkan oleh controller atau memiliki actions/progress terintegrasi.
- Torrent dengan sengaja mengembalikan `UNSUPPORTED_ENGINE`; tidak ada native jlibtorrent di APK.
- Belum ada Android unit/instrumentation/device test, build APK, tes kredensial nyata, atau pengukuran performa perangkat. Skenario usulan ada di `tests/integration/agen-b/SCENARIOS.md`.

## Langkah berikutnya

1. Pantau PR C #6 (head `d1f51b7`, CI `49496791865` lulus, masih open). Setelah workflow/report masuk `main`, `git fetch origin`, baca Checkstyle summary/artifact untuk run B, lalu perbaiki finding Detekt sebelum mengklaim compile.
2. PR A #9 memuat draf seluruh API issue #7 tetapi belum merge; CI terbaru `49528575259` lulus, dan setelah `contract-v0` masuk `main`, implementasikan adaptor di `:core:transfer`/`:core:stream` memakai fakes A dan hapus port placeholder yang digantikan.
3. Tuntaskan backup remote commit/versioning dan retry-safe fingerprint sebelum mengklaim restore/backup lengkap; semantik lokal source/glob kini ditangani di `BackupTreeScanner` dan `BackupPlanner.missingPaths`.
4. Jalankan skenario perangkat arm64 pada `tests/integration/agen-b/SCENARIOS.md` ketika build/perangkat tersedia; gerbang B-G2..G5 tetap tertahan sampai bukti ada.
