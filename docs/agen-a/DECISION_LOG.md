# Log keputusan Agen A

## D-REA-001 — Belum memilih binding Telegram

- **Tanggal:** 2026-12-15 UTC.
- **Konteks:** A2 membandingkan TDLib resmi, tdlibx, tdlib-kmp, TDLight Java, dan Telegram4J MTProto; proyek target Kotlin Android arm64-v8a, Kotlin 2.4.10/JDK 17.
- **Opsi:** official Java/JNI, tdlibx wrapper, tdlib-kmp, TDLight Java, atau MTProto JVM.
- **Bukti:** official TDLib Java/JNI example dan Android native build docs; tdlibx Android Java wrapper dan satu static arm64 artifact; tdlib-kmp typed coroutine receiver but Kotlin 2.5/JDK 21/four ABIs; TDLight README Java 17–21 and desktop classifiers; Telegram4J internals not reviewed. Detail di `docs/agen-a/rea/{tdlib,tdlibx,tdlib-kmp,tdlight-java,Telegram4J}.md`.
- **Keputusan:** **tidak memilih/mengadopsi binding pada A2**. Diperlukan verifikasi ABI/alignment, Android packaging, request/update dispatch, multiple clients, auth and close lifecycle, license transitive components, artifact size and runtime memory before decision.
- **Cara membalikkan:** pada A4 jalankan prototipe peringkat terpilih di harness proyek/CI, dokumentasikan artifact hash/ELF alignment, test real account only when dedicated credentials exist, and compare lifecycle/memory. Tidak ada benchmark/live Telegram result saat ini.

## D-REA-002 — Bot API sample tidak diadopsi

- **Tanggal:** 2026-12-15 UTC.
- **Konteks:** CloudGallery memakai Telegram Bot API untuk upload/download.
- **Bukti:** `CloudGallery@9a55b2f5f253420cbd09f581263020f88bd1e24c: app/src/main/java/com/akslabs/cloudgallery/api/BotApi.kt:111-207,296-300`; master prompt A4 melarang Bot API untuk transfer.
- **Keputusan:** catat sebagai arsitektur pembanding saja; jangan adopsi atau menyalin kode. Tidak mengubah keputusan proyek.
- **Cara membalikkan:** tidak dapat dibalik tanpa perubahan eksplisit dari pemilik proyek terhadap batas Kotlin/Telegram architecture; tidak diasumsikan.

## D-A3-001 — Kontrak A3 adalah seam, bukan implementasi binding

- **Tanggal:** 2026-12-15 UTC.
- **Konteks:** A3 perlu memberi B/C API stabil sebelum adapter/storage A4; issue #7 meminta BotPool, range/part, ledger/cooldown, cache cleanup, dan TimeSource.
- **Keputusan:** tetapkan Kotlin contracts di modul A yang telah dimiliki (`:core:model`, `common`, `telegram`, `botpool`, `chunk`, `database`, `security`, `index`, `sync`) dan sediakan fakes di `:core:testing`. `TelegramClient` tetap binding-neutral, memakai user-session MTProto/TDLib semantics, dan tidak mengizinkan Bot API transfer.
- **Bukti:** A2 `rea/SYNTHESIS-A.md`, status/backlog bootstrap issue #2, serta request issue #7. File `docs/agen-b/CONTRACTS.md` yang disebut issue #7 tidak ada dalam checkout saat A3 disiapkan.
- **Batas:** branch draft bukan persetujuan lintas agen; jangan menerbitkan `contract-v0` sebelum review dan merge ke `main`.
- **Cara membalikkan:** ubah dengan prosedur `contract-change` sebelum tag; setelah tag, gunakan versi/kompatibilitas kontrak baru.

## D-A3-002 — Ukuran plain/stored dan reconciliable part ledger

- **Tanggal:** 2026-12-15 UTC.
- **Konteks:** file terenkripsi mempunyai framing/authentication overhead; send timeout tidak membuktikan Telegram tidak membuat pesan.
- **Keputusan:** `PartIdentity` mencatat plain/stored size dan SHA-256 secara terpisah; ledger unik pada `(fileId, partIndex)`, memagari setiap mutasi dengan kecocokan identitas penuh dan fencing token, dan state `SENDING`/`OUTCOME_UNKNOWN` hanya kembali retryable sesudah remote reconciliation yang terminal dan authoritative. `AccountCooldown.resumeAt` memakai absolute wall-clock time; elapsed time memakai monotonic clock.
- **Bukti:** source-policy patterns dan failure classes di `rea/SYNTHESIS-A.md` serta requirements issue #7. Ini keputusan API/desain, belum implementasi Room/Telegram.
- **Batas:** ukuran part, RPC fragmentation, retry/pacing, resume margin dan kuota Telegram tetap bukan nilai yang diverifikasi.

## D-A3-003 — Fake cryptor bukan fallback keamanan

- **Tanggal:** 2026-12-15 UTC.
- **Konteks:** consumers memerlukan fake agar tests berjalan sebelum algoritma/key lifecycle final.
- **Keputusan:** `FakeChunkCryptor` memakai identity/no-crypto hanya di `:core:testing`, diberi peringatan eksplisit dan tidak boleh dipasang ke production. `FileKeyReference` opaque; algoritma, frame size, key wrapping, rotation dan Keystore implementation tetap belum dipilih.
- **Bukti:** D-REA-001/REA limitations dan ketiadaan runtime/security review pada A3.
- **Cara membalikkan:** implementasi real hanya melalui A4 setelah cryptographic design, Keystore lifecycle, license/dependency review, unit/security tests dan review.

## D-A3-004 — CI coverage modul A masih pending

- **Tanggal:** 2026-12-15 UTC.
- **Konteks:** `scripts/ci-verify.sh` menjalankan app build/test/lint dan global `ktlintCheck`/`detekt`; belum ada task `:core:testing:testDebugUnitTest` atau compile task A eksplisit.
- **Keputusan:** catat keterbatasan; minta Agent C memperluas CI coverage bersama request issue #8. Tidak mengedit workflow/scripts milik C tanpa prosedur cross-fix.
- **Bukti:** inspeksi lokal `scripts/ci-verify.sh` dan `.github/workflows/ci.yml`; local `:core:testing:testDebugUnitTest` berhenti sebelum build karena sandbox tidak memiliki Java/JDK. Model, Security, dan Sync findings dikoreksi; `SyncCoordinator.synchronize` menjadi satu baris setelah run `49504139643` mengidentifikasi tiga `FunctionSignature` whitespace findings. Rerun `49504728995` melewati Sync lalu gagal di Telegram dengan 17 findings. `49505258678` memberi sepuluh anotasi `SpacingBetweenDeclarationsWithComments`; blank lines auth/failure types ditambahkan. Agregasi satu anotasi di `49518779081` mengungkap tujuh temuan layout pada `TelegramOperationException` dan `TelegramClientProvider.open`; keduanya dikoreksi. Run `49519395701` melewati Telegram lalu gagal di `:core:testing:detekt` dengan 94 findings. Reporter sementara dipecah menjadi 20 temuan per annotation; `49520734293` memberi daftar penuh dan semuanya dikoreksi. `49521788691` menemukan dua `Wrapping` findings pada condition di ledger; line breaks ditambahkan. `49522329864` menemukan satu `Indentation` finding pada closing parenthesis; indent diperbarui. Android CI `49523476188` lulus pada cleanup code head `d58ac5e`; run `49524140160` juga lulus pada head `8ac293c`. Setelah PR C #6 merge ke `main` (`88c4942`), run `49532287339` menemukan konflik alias JUnit di merge ref; branch A disinkronkan, lalu alias JUnit duplikat di blok A dihapus agar memakai alias bersama C. Rerun `49532693894` pada head `1ff1e21` lulus, tetapi tetap tidak menguji `:core:testing:testDebugUnitTest` atau compile task A eksplisit. Helper sementara sudah dihapus. Permintaan task A disampaikan lewat issue #8 comments `7732511752` dan `7733130701`; CI C yang sudah merge mencakup enam modul B dan `:core:designsystem:testDebugUnitTest`, bukan task A. Tidak ada wilayah C yang diedit.
- **Cara membalikkan:** setelah CI memanggil task A yang relevan dan run lulus, perbarui status dengan run URL/commit serta task tepat yang diuji.

## D-A4-001 — mulai persistence draft dengan platform SQLite untuk FileCatalog

- **Tanggal:** 2026-12-15 UTC.
- **Konteks:** pengguna mengarahkan A melanjutkan implementasi dari kontrak draft tanpa menunggu review formal. `:core:database` saat ini hanya berisi repository interfaces; tidak ditemukan Room/SQLite, entity, atau DAO.
- **Opsi:** tunda seluruh adapter sampai review; tambah Room/KSP/dependency baru; atau buat slice terbatas memakai Android `SQLiteOpenHelper` yang sudah tersedia dari platform.
- **Bukti:** inspeksi `core/database` dan build convention Android library; version catalog memiliki Robolectric alias untuk local Android API tests, tetapi tidak memiliki Room alias. Sandbox tidak menyediakan Java/JDK.
- **Keputusan:** implementasikan `SqliteFileCatalog` saja pada draft A4, dengan schema v1, parameterized CRUD, tombstone, dan timestamp seconds+nanos; tambahkan Robolectric test definitions. Tidak menambah runtime dependency. SQLite call tetap sinkron sehingga caller harus memakai background dispatcher. Account, cooldown, ledger, migrations, app wiring, dan transaksi/concurrency semantics belum diimplementasikan.
- **Batas:** ini pilihan implementasi awal yang terbatas, bukan persetujuan API A3, bukan keputusan bahwa SQLite akan dipakai untuk semua stores, bukan klaim production-ready, dan bukan dasar untuk tag `contract-v0`. Compile/JUnit/CI untuk perubahan ini belum dijalankan.
- **Cara membalikkan:** adapter tetap replaceable melalui `FileCatalog`; sebelum app wiring, dapat diganti dengan Room atau implementasi lain melalui migration/data-preservation plan dan tests.

## D-A4-002 — perluas SQLite schema untuk account dan cooldown metadata

- **Tanggal:** 2026-12-15 UTC.
- **Konteks:** setelah `FileCatalog` awal, A4 memerlukan penyimpanan non-secret account metadata dan absolute cooldown deadline agar kontrak dasar tidak hanya berupa interface.
- **Bukti:** `TelegramAccountStore` dan `AccountCooldownStore` sudah tersedia sebagai kontrak A3; `TelegramAccount` tidak memuat kredensial/session material, sedangkan `AccountCooldown.resumeAt` adalah `Instant`.
- **Keputusan:** pada database yang sama implementasikan `SqliteTelegramAccountStore` dan `SqliteAccountCooldownStore`; naikkan schema ke v2 dengan migrasi v1→v2 yang hanya menambahkan tabel tersebut dan mempertahankan file catalog. Timestamp diserialisasi sebagai epoch seconds+nanos, enum reason sebagai nilai nama terbatas. Upload ledger tetap belum diimplementasikan.
- **Batas:** migrasi, test definitions, dan store implementations belum compile/JUnit validated; tidak ada app wiring atau multi-process test. SQLite API tetap synchronous; caller harus memakai background dispatcher. Ini tetap implementasi draft, bukan persetujuan API atau keputusan production final.
- **Cara membalikkan:** store interfaces tetap provider-neutral; schema dapat dimigrasikan atau diganti sebelum app wiring jika ada hasil review/tes yang mengharuskan perubahan.
