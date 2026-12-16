# Backlog Agen A

Diperbarui: 2026-12-15 UTC. A2 REA/A-G1 selesai; draft A3 Contract v0 + Fake masuk main lewat PR #9 (`5820091`), tanpa review decision atau tag. Atas arahan pengguna, implementasi A4 terbatas dilanjutkan di atas draft tanpa mengklaim persetujuan API.

## A2 / A-G1 — selesai

1. **[SELESAI] Coverage dan inventaris** — `rea/COVERAGE.md`, path-level status/inventaris 10 repo.
2. **[SELESAI] Repo summaries** — lima wajib + lima kandidat di `rea/<repo>.md`; catatan modul di `rea/<repo>/*.md`.
3. **[SELESAI] Deep Teldrive** — `rea/teldrive-botpool.md`.
4. **[SELESAI] Synthesis dan handoff** — `rea/SYNTHESIS-A.md`, `rea/FOR-B.md`, `rea/FOR-C.md`; issue #3/#2 telah dikomentari.
5. **[SELESAI] Extra repo coordination** — `rea/EXTRA-REPOS.md`, 5/6 slot A dipakai.
6. **[SELESAI] A-G1 static review** — 35 Markdown, 16 artifact wajib, 362 line citations, 38 explicit pins; tidak ada path/range/link lokal/placeholder/whitespace error.
7. **[SELESAI] A2 PR #9** — commits `d604620` dan `5e7ab24` sudah di-push; PR #9 juga memuat draft A3 dan sudah merge sebagai `5820091`; tidak ada review decision yang tercatat. Setelah PR C #6 merge (`88c4942`), alias JUnit bersama dipakai dari catalog C. Run `49532287339` gagal pada konfigurasi karena definisi JUnit duplikat; setelah alias A duplikat dihapus, run `49532693894` lulus pada head `1ff1e21`; run `49533098703` pada committed head `e482191` juga lulus untuk `Debug build, tests, lint` dan melewati `Main release artifact`. Keduanya mendahului perubahan working tree A4 saat ini. A-specific compile/JUnit tetap tidak dijalankan.

## A3 / Contract v0 + Fake — draft, belum disetujui

8. **[DRAFT DI BRANCH] Public contracts** — `docs/agen-a/CONTRACTS.md` dan API Kotlin di `:core:model`, `common`, `telegram`, `botpool`, `chunk`, `database`, `security`, `index`, dan `sync`. Penuhi enam kebutuhan issue #7: BotPool/cancellable range, part-level random access, plain/stored bytes, idempotency ledger + cooldown `resumeAt`, cache optimize API, dan `TimeSource`.
9. **[DRAFT DI BRANCH] Fakes** — `:core:testing` menyediakan deterministic time/client/pool, in-memory catalog/ledger/cooldown/index/checkpoint, key-store, chunk codec/reader, provider, dan sync fake.
10. **[TEST DEFINITIONS ADDED; NOT RUN]** — JUnit tests mencakup ledger fencing/reconcile (termasuk penolakan claim dengan identitas penuh yang tidak cocok), fake Telegram range/auth, pool lease/cooldown, chunk sizing/range, index compare-and-set, serta wall/monotonic clock. A module compile/JUnit tetap belum dibuktikan.
11. **[HISTORIS: GLOBAL CI PASSED / A MODULE TESTS THEN PENDING]** — local Gradle test gagal sebelum konfigurasi karena Java/JDK tidak tersedia. CI menjalankan build/test/lint `:app` dan global ktlint/Detekt, namun tidak menjalankan `:core:testing:testDebugUnitTest` atau compile task A eksplisit. BotPool, Chunk, Common, Database, Index, dan Model formatting findings telah diperbaiki. Run `49502985062` mengidentifikasi dua Security findings yang telah diperbaiki. Run `49504139643` mengidentifikasi tiga Sync `FunctionSignature` findings; signature sudah diringkas. Rerun `49504728995` melewati Sync lalu gagal di Telegram dengan 17 findings. Run `49505258678` memperlihatkan sepuluh spacing annotations pada documented auth/failure members; sudah diperbaiki. Run `49518779081` menunjukkan tujuh Telegram findings tambahan pada `TelegramOperationException`/`TelegramClientProvider.open`; keduanya diperbaiki. Rerun `49519395701` lolos Telegram tetapi gagal di `:core:testing:detekt` dengan 94 findings. Run `49520734293` menampilkan temuan lengkap dalam lima kelompok; signature, unnecessary Unit, when spacing, import order, wrapping, serta TooManyFunctions pada fake client sudah dikoreksi. Rerun `49521788691` menyisakan dua `Wrapping` issues pada kondisi parenthesized ledger; `49522329864` menyisakan satu `Indentation`; keduanya diperbaiki. Android CI `49523476188` lulus pada cleanup code head `d58ac5e`; run `49524140160` lulus pada head `8ac293c`. Setelah PR C #6 merge ke `main` (`88c4942`), run `49532287339` gagal sebelum compile akibat alias JUnit duplikat; branch A disinkronkan dan alias A duplikat dihapus. Run `49532693894` lulus pada head `1ff1e21` dengan release-artifact job dilewati. Workflow tidak menjalankan `:core:testing:testDebugUnitTest` atau compile task A eksplisit. Helper diagnostik sudah dihapus. Permintaan task A kepada C ada di issue #8 comments `7732511752` dan `7733130701`; tidak ada file/workflow C yang diedit.
12. **[REVIEW TERPISAH DARI IMPLEMENTASI]** — PR #9 sudah merge ke main (`5820091`); tidak ada review decision yang tercatat. Komentar B di issue #7 menilai draft head `3ad8ed3` mencakup enam kebutuhan tanpa meminta perubahan. Pengembangan terbatas boleh berlanjut di atas draft; jangan menyebut API disetujui atau membuat tag `contract-v0` sebelum proses review/merge yang sesuai.

## A4 awal — draft implementasi, belum diverifikasi

13. **[DRAFT DI BRANCH] SQLite metadata stores** — `SqliteFileCatalog`, `SqliteTelegramAccountStore`, dan `SqliteAccountCooldownStore` memakai satu database Android `SQLiteOpenHelper` tanpa runtime dependency baru. Schema v2 menyimpan file/tombstone, non-secret account metadata, dan cooldown deadlines dengan timestamp seconds+nanos. Migrasi v1→v2 menambah dua tabel tanpa menghapus file catalog; migrasi versi lain belum tersedia. Robolectric tests untuk CRUD, reopen, dan upgrade lulus di CI `49607732424` pada SDK 35. API A3 tetap draft dan tidak dianggap disetujui.
14. **[PROTOTIPE / CI TERHAMBAT] Room dan upload ledger** — Room 2.8.5 + FTS4 prototipe terisolasi, belum tervalidasi: CI `49614617150` gagal Metaspace OOM. Compile error tes pada run `49616676753` diperbaiki `dacdde5`; run `49626375925` gagal di lint. C menyiapkan konfigurasi CI di PR #13 (run `49622774693` lulus pada branch C, belum merge atau diuji dengan perubahan A). Schema JSON belum dikomit; belum ada WAL, migrasi aman v1/v2, wiring, atau upload ledger. Selaraskan database dengan Room, schema export, WAL, FTS serta migrasi aman dari SQLite draft sesuai `ROOM-MIGRATION-PLAN.md`; ledger perlu transaksi, identity penuh, fencing, reconciliation dan concurrency tests. Tidak menyentuh wilayah C.
15. **[SEBAGIAN DRAFT] A4/A5 adapter lain** — `core:chunk` memiliki mapper, planner dan hasher SHA-256 rentang dengan pembatalan. Kompilasi JVM standalone Kotlin 2.4.10 strict dan 11 tes JUnit mapper/planner/hasher lulus; Android Gradle/CI untuk hasher masih pending. Manifest serialization, chunk crypto, Telegram binding/auth, bot pool produksi dan index/sync masih belum selesai. Binding/native/crypto belum dipilih.
16. **[BELUM / tergantung kredensial-perangkat] Runtime verification** — device ARM64/native, Telegram test account/channel, FLOOD_WAIT dan RAM. Jangan pakai akun produksi untuk beban.
17. **[BELUM] Dokumen final Agen A** — architecture, limitations, performance, license notes, need-from-user, status/backlog gabungan.

## Batas kerja saat ini

- Branch tetap `arena/721ff746-kot-tel`; push hanya ke branch ini.
- Pertahankan `M gradlew.bat` unstaged; jangan stage `.refs/` atau kode reference repo.
- Lanjutkan hanya implementasi A yang terbatas pada kontrak draft; jangan menyatakan API disetujui atau menerbitkan `contract-v0`.
- Tidak memilih binding atau crypto final, tidak memverifikasi Telegram size/rate limits, tidak mengubah workflow/file C, dan tidak menyatakan CI/test lulus tanpa bukti.

## LANGKAH BERIKUTNYA — checkpoint 2026-12-16 UTC

1. Cek `gh pr view 13 --json state,headRefOid,mergeCommit` dan `git fetch origin main`; bila mitigasi C sudah masuk main, integrasikan main ke branch aktif tanpa men-stage perubahan C lokal, lalu jalankan full CI PR #14. Jangan merge PR #13 sendiri.
2. Jalankan `./gradlew :core:database:testDebugUnitTest :core:chunk:testDebugUnitTest :core:testing:testDebugUnitTest` saat JDK dan Android SDK tersedia; sekarang SDK tidak tersedia. Tes `RoomPrototypeDatabaseTest.tombstoneCanBeRestoredWithoutDuplicatingOrRetainingStaleSearchRows` dan `SqliteAccountCooldownStoreTest.deletingAccountDoesNotDeleteCooldownAndPreservesNegativeEpochPrecision` baru didefinisikan, belum diuji Android. Python SQLite 3.40.1 FTS4 dan DDL draft hanya smoke SQL desktop.
3. Gunakan `ROOM-MIGRATION-PLAN.md` untuk merancang pemetaan ID teks/FTS rowid dan protokol cutover/recovery yang aman; jangan migrate file nyata atau melakukan destructive fallback sebelum tervalidasi. Tentukan kebijakan MATCH, validasi schema export, WAL dan migrasi v1/v2; implementasi ledger persisten masih pending.
4. Run `49700432154` gagal lint pada head `8220e33`; stack terpotong, penyebab spesifik tidak diketahui. PR #13 head `3042a9d` belum merge; hasil C tidak membuktikan CI A. Jangan mengubah file C atau men-stage perubahan pre-existing.

## Tindak lanjut CI main

- PR #14: run `49604223559` lulus job debug termasuk tes `:core:testing`. Commit `6a11f25` menambahkan dependensi task chunk/database ke tes tersebut tanpa mengedit CI C. Setelah run `49607401701` menemukan SDK 37 memerlukan Java 21 pada Robolectric, tes database dikonfigurasi SDK 35 (`fdeea72`). Run `49607732424` pada `fdeea72` lulus job debug termasuk task test chunk, database dan testing; release-artifact dilewati. Ini belum memvalidasi SDK 37, device, atau Room. Diagnostik sementara dihapus pada `85cf062`.

- Run `49577737070` gagal `:core:testing:compileDebugKotlin`: callable reference member-extension di `InMemoryUploadPartLedger.kt:179`. Sudah diubah menjadi lambda dan terverifikasi dalam CI `49607732424`. Main sekarang menjalankan task A setelah PR C #12.
