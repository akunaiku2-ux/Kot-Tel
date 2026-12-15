# Backlog Agen C

Urutan berdasarkan prompt C1–C9; status berubah setelah ada bukti.

1. **[SELESAI] C-F1 Bootstrap** — PR #1 merged (63f70d0), tag `bootstrap-ready`, CI run 49480039773 hijau, issues Agen A/B #2/#3.
2. **[SELESAI — PR #4 merged] C5 Optimasi CI** — wrapper 9.9.4 + checksum, parallel CI worker2, docs-only path ignore. CI runs 49480796657 (3m00s) dan 49481389364 (2m57s) hijau; merge commit `eb0797e`.
3. **[SELESAI] C3 Riset desain** — coverage wajib, `design/DESIGN_LANGUAGE.md`, referensi dan lisensi; tidak ada kode/aset/dependency yang diadopsi.
4. **[SELESAI — PR #6 merged `88c4942`] C2 / G2 Design System** — theme/tokens, reusable components, light/dark previews, progress-label tests dan empat Compose semantics/UI tests melalui Robolectric lulus pada run `49496028509`.
   - Issue #8 ditindaklanjuti di PR #6: CI enam modul, HiltWorkerFactory/WorkManager, dan report Detekt artifact lulus pada run `49492496376`; penambahan dependencies app ke transfer/backup ditunda sampai C4 menghubungkan API B.
   - Issue #11: common pins C diselaraskan ke WorkManager `2.12.0` dan AndroidX Hilt Work `1.4.0`; CI run `49494133102` lulus untuk app. Menunggu B mengganti version refs namespaced dengan common pins pada wilayah B.
5. **[AKTIF — baseline CI hijau] C4 app shell** — satu Activity, Navigation Compose type-safe, Hilt/ViewModel, onboarding/akun/drive/pengaturan, DataStore, Coil boundary, StrictMode + LeakCanary debug; local auth fake berlabel jelas dan tidak menghubungi Telegram. Baseline build/test/lint/Detekt lulus pada run PR #13 `49550325350` (3m23s, commit `30ca039`).
   - Tambahkan `:core:transfer`/`:core:backup` pada app classpath ketika API B dihubungkan agar Hilt mengagregasi `@HiltWorker` factories.
6. **[AKTIF — perbaikan CI] C4 feature modules & layar MUST** — `:feature:filedetail` memiliki route, ViewModel UDF, local sample fake, loading/missing/error/content UI, disabled actions sampai service tersedia, English/Indonesian strings, adaptive width, dan Compose + ViewModel tests. Run `49552991613` menemukan compile error; `e408514` memperbaikinya. Reporter JUnit menemukan urutan assertion viewport pada `49555267611`/`49556244874`; test tidak lagi gagal pada `49557256741`. Detekt kemudian menemukan `LongMethod`, lalu `TooManyFunctions` dan `FunctionSignature` pada `49558473543`; route registration dipindah ke `AppDestinations.kt`. Run `49559844209` menemukan akses private `navigateToTopLevel` lintas file; visibilitasnya kini internal, CI rerun pending. Masih harus memindahkan/melengkapi onboarding/accounts/drive/settings ke modul masing-masing dan membangun transfers, player, channels/bot, cache. Backup/torrent/sync SHOULD. Semua layar perlu loading/empty/error, aksesibilitas, adaptive layout, dan semantics tests.
7. **[BELUM] G3/G4 integrasi** — ganti fake ketika kontrak A/B tersedia, debug APK, test E2E, cek manifest/ABI.
8. **[BELUM] C7 release/hardening** — skrip lintas platform, R8, artifact release, signing, ukuran/composition, benchmark dan soak test.
9. **[BELUM] Dokumen akhir** — architecture, build/fallback, test/performance/limitations/licensing/status gabungan.

## LANGKAH BERIKUTNYA

Branch sesi `arena/39a0d7b2-kot-tel` melanjutkan PR #13 yang terbuka; baseline shell hijau pada run `49550325350`. Tests tidak gagal di `49557256741`; Detekt findings `LongMethod`, `TooManyFunctions`, dan `FunctionSignature` tercatat pada run `49558473543`. Routes dipindah ke `AppDestinations.kt`; run `49559844209` menemukan akses private pada extension navigasi top-level, kini dibuat internal. CI harus hijau sebelum lanjut ke MUST lain dan integrasi kontrak. Sandbox tetap tanpa JDK/Android SDK.
