# Status Agen B — Mesin Transfer & Media

Terakhir diperbarui: 2026-12-15 UTC. ID: `b`. Branch: `arena/2a27d055-kot-tel` (branch sesi Arena; nama branch tetap).

## Posisi

- B-G1 (REA/desain) selesai. Kerangka implementasi B untuk enam modul dan algoritma MVP tersedia; B-G2..G5 belum tercapai.
- Branch sesi berbasis `origin/main` `4a9b432`. Issue #7 (kontrak A), #8 (cakupan CI/report Detekt C), dan #11 (penyelarasan versi WorkManager/Hilt) terbuka sebagai permintaan koordinasi.
- Lima repositori referensi dan commit/licence dicatat di `rea/COVERAGE.md`; seluruh implementasi B ditulis ulang dan tidak menyalin kode referensi.
- Draf kontrak A v0 dan fake kini diajukan di PR #9 (HEAD `3ad8ed3`), tetapi PR belum merge dan CI run `49497395355` gagal; `origin/main` belum memiliki API itu. B tetap memakai port lokal; gateway transfer dan pembacaan byte/range masih adapter placeholder.
- Tooling sementara: JDK 21 + Kotlin 2.4.10 + ktlint 2.0.0 di `/tmp`; bukan bagian repo.

## Bukti yang dijalankan

- Harness JVM murni (`tests/integration/agen-b/AlgorithmChecks.kt`) dikompilasi dan dijalankan; output: `AGENT-B-ALGORITHM-CHECKS-PASS: transfer, range, cache, backup, fetch, torrent; exhaustive small part ranges`.
- ktlint 2.0.0 memeriksa keenam tree `src/**/*.kt` serta `tests/integration/agen-b/AlgorithmChecks.kt`; exit 0. Repo `.editorconfig` masih memuat nilai `ktlint_code_style=official` yang diperingatkan ktlint; lint tetap memakai default resmi.
- `:core:transfer` menyediakan Hilt `@HiltWorker` + scheduler WorkManager dengan constraint jaringan dan exponential retry. PR C #6 memasang `HiltWorkerFactory`, tetapi app belum bergantung pada modul transfer/backup untuk aggregate bindings; follow-up diminta di issue #8.
- CI PR #10 yang memakai workflow `main` lama **gagal** pada `:core:backup:detekt`: run awal `49492641637` melaporkan 233 issues; run terbaru pada HEAD `78348d8` (`49494284867`) melaporkan 240 issues. Task assemble berhenti sebelum kode Android terkompilasi. Check annotation menyediakan ringkasan kegagalan, tetapi tidak daftar temuannya; unduhan artifact Actions dari run C juga berakhir EOF. C menanggapi dengan PR #6 yang menambah build/test enam modul, Hilt WorkerFactory, dan report Detekt; head PR #6 saat ini (`d1f51b7`) lulus pada CI `49496791865`, PR mergeable tetapi masih terbuka sehingga workflow/report belum masuk ke basis PR #10.
- Ini **bukan** bukti compile/test Android. Gradle/Android SDK tidak tersedia lokal dan CI belum mencapai compile keenam modul B.

## Status integrasi/kejujuran

- Transfer persisten, kebijakan network/cooldown/retry, HTTP fetcher, loopback/Media3 bridge, cache, SAF scanner/backup scheduling, dan torrent policy tersedia sebagai implementasi awal.
- Transfer gateway gagal eksplisit sampai kontrak A v0 tersedia. `PartRangeSource` juga placeholder, sehingga stream belum dapat membaca file sungguhan. OkHttp fetcher belum tersambung ke gateway, jadi jalur `FETCH` queue belum bekerja end-to-end; ledger job_parts belum dipakai untuk resume idempoten per-part.
- Backup mengambil persistable SAF tree permission, menerapkan include/exclude glob sebelum hash, dan menjadwalkan scan. Rekonsiliasi kini membedakan berkas yang ada di sumber dari berkas yang dipilih glob, mempertahankan entri yang dikecualikan, serta menangani scan kosong tanpa query yang tidak lengkap; remote/versioning tetap belum tuntas dan fingerprint dicatat setelah enqueue, bukan setelah transfer sukses. Pemulihan/retensi remote belum dapat diklaim end-to-end.
- Foreground worker transfer membuat notification channel, tetapi service shells transfer/torrent belum diluncurkan oleh controller atau memiliki actions/progress terintegrasi.
- Torrent dengan sengaja mengembalikan `UNSUPPORTED_ENGINE`; tidak ada native jlibtorrent di APK.
- Belum ada Android unit/instrumentation/device test, build APK, tes kredensial nyata, atau pengukuran performa perangkat. Skenario usulan ada di `tests/integration/agen-b/SCENARIOS.md`.

## Langkah berikutnya

1. Minta CI C menjalankan `assembleDebug` dan `testDebugUnitTest` untuk enam modul B; perbaiki temuan compiler di PR B yang sama.
2. Setelah kontrak A v0 masuk, implementasikan adapter transfer/range dan hapus binding placeholder.
3. Tuntaskan backup remote commit/versioning dan retry-safe fingerprint sebelum mengklaim restore/backup lengkap.
4. Jalankan skenario perangkat arm64 pada `SCENARIOS.md`; gerbang B-G2..G5 tetap tertahan sampai bukti ada.
