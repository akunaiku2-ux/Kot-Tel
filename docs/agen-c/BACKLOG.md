# Backlog Agen C

Urutan berdasarkan prompt C1–C9; status berubah setelah ada bukti.

1. **[SELESAI] C-F1 Bootstrap** — PR #1 merged (63f70d0), tag `bootstrap-ready`, CI run 49480039773 hijau, issues Agen A/B #2/#3.
2. **[SELESAI — PR #4 merged] C5 Optimasi CI** — wrapper 9.9.4 + checksum, parallel CI worker2, docs-only path ignore. CI runs 49480796657 (3m00s) dan 49481389364 (2m57s) hijau; merge commit `eb0797e`.
3. **[SELESAI] C3 Riset desain** — coverage wajib, `design/DESIGN_LANGUAGE.md`, referensi dan lisensi; tidak ada kode/aset/dependency yang diadopsi.
4. **[AKTIF — PR #6] C2 / G2 Design System** — theme/tokens, reusable components, light/dark previews dan progress-label tests lulus CI. Empat Compose semantics/UI tests ditambahkan melalui Robolectric; run `49494832236` gagal saat compile unit tests, run `49495377522` menemukan import `assertExists` unresolved; diganti dengan `assertIsDisplayed` dan menunggu rerun. API tetap domain-netral.
   - Issue #8 ditindaklanjuti di PR #6: CI enam modul, HiltWorkerFactory/WorkManager, dan report Detekt artifact lulus pada run `49492496376`; penambahan dependencies app ke transfer/backup ditunda sampai C4 menghubungkan API B.
   - Issue #11: common pins C diselaraskan ke WorkManager `2.12.0` dan AndroidX Hilt Work `1.4.0`; CI run `49494133102` lulus untuk app. Menunggu B mengganti version refs namespaced dengan common pins pada wilayah B.
5. **[BELUM] C4 app shell** — Hilt, Navigation Compose type-safe, settings, onboarding dan akun memakai kontrak/fake. Saat API B dihubungkan, tambahkan `:core:transfer`/`:core:backup` pada app classpath agar Hilt mengagregasi `@HiltWorker` factories.
6. **[BELUM] C4 layar MUST** — drive, detail, transfers, player, channels/bot, cache, settings; backup/torrent/sync SHOULD.
7. **[BELUM] G3/G4 integrasi** — ganti fake ketika kontrak A/B tersedia, debug APK, test E2E, cek manifest/ABI.
8. **[BELUM] C7 release/hardening** — skrip lintas platform, R8, artifact release, signing, ukuran/composition, benchmark dan soak test.
9. **[BELUM] Dokumen akhir** — architecture, build/fallback, test/performance/limitations/licensing/status gabungan.

## LANGKAH BERIKUTNYA

Perbaiki kompilasi Compose semantics/UI tests baru dan rerun CI; setelah pass, lanjutkan coverage komponen lain. Pertahankan preview light/dark dan API/domain netral sampai kontrak A/B dipublikasikan. CI menjadi bukti build karena sandbox lokal tidak menyediakan Java/JDK/Android SDK.
