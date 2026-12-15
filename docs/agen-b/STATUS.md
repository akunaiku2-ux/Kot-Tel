# Status Agen B — Mesin Transfer & Media

Terakhir diperbarui: 2026-12-15 UTC. ID: `b`. Branch: `arena/2a27d055-kot-tel` (branch sesi Arena; nama branch tetap).

## Posisi

- B-G1 (REA/desain) selesai. Kerangka implementasi B untuk enam modul dan algoritma MVP tersedia; B-G2..G5 belum tercapai.
- Branch PR #10 berada di `629f639` (remote sama), berdasarkan merge main `88c4942`; `origin/main` kini `56d8d4b` setelah PR C #12. PR #10 masih OPEN. Merge lokal main terbaru terhalang oleh diff line-ending-only `gradlew.bat`, yang sengaja tidak diubah atau dipentaskan; CI PR memakai workflow C terbaru. Issue #11 ditutup setelah B beralih ke alias WorkManager/Hilt bersama. PR A #9 masih OPEN sehingga kontrak A v0 belum masuk main.
- Lima repositori referensi dan commit/licence dicatat di `rea/COVERAGE.md`; seluruh implementasi B ditulis ulang dan tidak menyalin kode referensi.
- Draf kontrak A v0 dan fake ada di PR #9, masih OPEN dan belum merge. B sebelumnya meninjau signature pada head `915ef6e`; PR kini berada di head `e482191`. CI PR #9 `49533098703` lulus debug build/tests/lint dan ABI checks; API tetap belum ada di `origin/main`, jadi B memakai port lokal dan gateway/range masih placeholder.
- Tooling sementara: JDK 21 + Kotlin 2.4.10 + ktlint 2.0.0 di `/tmp`; bukan bagian repo.

## Bukti yang dijalankan

- Harness JVM murni (`tests/integration/agen-b/AlgorithmChecks.kt`) dikompilasi dan dijalankan; output: `AGENT-B-ALGORITHM-CHECKS-PASS: transfer, range, cache, backup, fetch, torrent; exhaustive small part ranges`.
- ktlint 2.0.0 memeriksa keenam tree `src/**/*.kt` serta `tests/integration/agen-b/AlgorithmChecks.kt`; exit 0. Repo `.editorconfig` masih memuat nilai `ktlint_code_style=official` yang diperingatkan ktlint; lint tetap memakai default resmi.
- `:core:transfer` menyediakan Hilt `@HiltWorker` + scheduler WorkManager dengan constraint jaringan dan exponential retry. PR C #6 memasang `HiltWorkerFactory`, tetapi app belum bergantung pada modul transfer/backup untuk aggregate bindings; follow-up diminta di issue #8.
- Run PR #10 `49536228920` pada HEAD `629f639` gagal di `:core:transfer:testDebugUnitTest`; review source menemukan ekspektasi scheduler yang salah untuk expired `USER_INITIATED` cooldown, lalu tes diperbaiki. Run `49553947161` pada HEAD `d53071d` melewati compile stream tetapi gagal di stream unit tests; part index dan prefetch setelah seek dikoreksi. Run `49554963218` gagal compile fetch akibat import `safeFileName` yang salah paket; perbaikannya di `cd0ec1c`. Run `49555939576` masih gagal di stream tests; ekspektasi `plainChunkOffset` dikoreksi. Run `49556815471` pada HEAD `09bab79` gagal KSP cache (`CacheDao` MissingType); import `CacheKind` ditambahkan. Run `49557853800` pada HEAD `e7fb7e8` bergerak melewati KSP cache dan backup compile (import `coroutineContext` diperbaiki), lalu gagal `:core:backup:testDebugUnitTest`. Review source menemukan mismatch urutan hasil retention: planner mengembalikan versi terbaru-terlama, sedangkan kontrak test meminta versi kadaluarsa tertua dahulu; planner kini mengembalikan yang tertua dahulu. Run `49559842898` pada HEAD `3424799` tidak menguji koreksi karena dependency resolution Maven Central terkena HTTP 429; rerun diminta; run `49560525949` lalu melewati HTTP 429 tetapi menemukan dua return type publik implisit di `CacheStore.kt` (`release` dan `enforceLimit`) dalam explicit API mode. Keduanya kini diberi tipe `Unit`; menunggu CI baru. Workflow memberi warning `checkstyle.xml` tidak ditemukan; permintaan report JUnit XML/HTML ada di issue #8.
- Pemeriksaan tambahan untuk guard path duplikat: `./scripts/verify-deps.sh` lulus (31 mapped modules), `git diff --check` lulus, dan source-wiring assertions Python lulus. Untuk stream, test suite dan harness kini memiliki kasus Range file kosong, multi-range/overshoot, offset maksimum yang valid, serta overflow stride; source assertions lulus, tetapi Kotlin test/harness belum dijalankan pada sesi ini.
- Verifikasi TOML/ref alias dan `./scripts/verify-deps.sh` lulus (31 mapped modules); pemeriksaan ini bukan build Android. CI terbaru bergerak melewati KSP cache dan mencapai kompilasi backup; import `coroutineContext` yang salah kini diperbaiki, menunggu CI. Full debug APK belum dibuktikan. Sandbox lokal tidak menyediakan Java/Gradle distribution/Android SDK untuk mengulang task tersebut.

## Status integrasi/kejujuran

- Transfer persisten, kebijakan network/cooldown/retry, HTTP fetcher, loopback/Media3 bridge, cache, SAF scanner/backup scheduling, dan torrent policy tersedia sebagai implementasi awal.
- Transfer gateway gagal eksplisit sampai kontrak A v0 tersedia. `PartRangeSource` juga placeholder, sehingga stream belum dapat membaca file sungguhan. OkHttp fetcher belum tersambung ke gateway, jadi jalur `FETCH` queue belum bekerja end-to-end; ledger job_parts belum dipakai untuk resume idempoten per-part.
- Backup mengambil persistable SAF tree permission, menerapkan include/exclude glob sebelum hash, dan menjadwalkan scan. Rekonsiliasi kini membedakan berkas yang ada di sumber dari berkas yang dipilih glob, mempertahankan entri yang dikecualikan, serta menangani scan kosong tanpa query yang tidak lengkap dan menggagalkan scan bila ID direktori berulang atau path relatif ambigu; remote/versioning tetap belum tuntas dan fingerprint dicatat setelah enqueue, bukan setelah transfer sukses. Riwayat run yang gagal kini menyimpan penghitung added/changed/deleted yang telah terantre/dihapus tanpa mencampur semua pekerjaan antre ke kolom added. Pemulihan/retensi remote belum dapat diklaim end-to-end.
- Foreground worker transfer membuat notification channel, tetapi service shells transfer/torrent belum diluncurkan oleh controller atau memiliki actions/progress terintegrasi.
- Torrent dengan sengaja mengembalikan `UNSUPPORTED_ENGINE`; tidak ada native jlibtorrent di APK.
- Belum ada Android unit/instrumentation/device test, build APK, tes kredensial nyata, atau pengukuran performa perangkat. Skenario usulan ada di `tests/integration/agen-b/SCENARIOS.md`.

## Langkah berikutnya

1. Selidiki kegagalan `:core:transfer:testDebugUnitTest` pada CI HEAD `00a80c2` (`49535441812`), mengulang hasil pada code HEAD `a2b8713` (`49533615732`); unduhan log saat ini berakhir EOF, jadi jangan menebak tes mana yang gagal atau mengklaim gerbang hijau. Setelah log tersedia, perbaiki lalu jalankan ulang CI.
2. PR A #9 masih OPEN dan memuat draf API; setelah `contract-v0` masuk `main`, implementasikan adaptor di `:core:transfer`/`:core:stream` memakai fakes A dan hapus port placeholder yang digantikan.
3. Tuntaskan backup remote commit/versioning dan retry-safe fingerprint sebelum mengklaim restore/backup lengkap; semantik lokal source/glob kini ditangani di `BackupTreeScanner` dan `BackupPlanner.missingPaths`.
4. Jalankan skenario perangkat arm64 pada `tests/integration/agen-b/SCENARIOS.md` ketika build/perangkat tersedia; gerbang B-G2..G5 tetap tertahan sampai bukti ada.
