# Backlog Agen C

Urutan berdasarkan prompt C1–C9; status berubah setelah ada bukti.

1. **[SELESAI] C-F1 Bootstrap** — PR #1 merged (63f70d0), tag `bootstrap-ready`, CI run 49480039773 hijau, issues Agen A/B #2/#3.
2. **[SELESAI — PR #4 merged] C5 Optimasi CI** — wrapper 9.9.4 + checksum, parallel CI worker2, docs-only path ignore. CI runs 49480796657 (3m00s) dan 49481389364 (2m57s) hijau; merge commit `eb0797e`.
3. **[SELESAI] C3 Riset desain** — coverage wajib, `design/DESIGN_LANGUAGE.md`, referensi dan lisensi; tidak ada kode/aset/dependency yang diadopsi.
4. **[SELESAI — PR #6 merged `88c4942`] C2 / G2 Design System** — theme/tokens, reusable components, light/dark previews, progress-label tests dan empat Compose semantics/UI tests melalui Robolectric lulus pada run `49496028509`.
   - Issue #8 ditindaklanjuti di PR #6: CI enam modul, HiltWorkerFactory/WorkManager, dan report Detekt artifact lulus pada run `49492496376`; penambahan dependencies app ke transfer/backup ditunda sampai C4 menghubungkan API B.
   - Issue #11: common pins C diselaraskan ke WorkManager `2.12.0` dan AndroidX Hilt Work `1.4.0`; CI run `49494133102` lulus untuk app. Menunggu B mengganti version refs namespaced dengan common pins pada wilayah B.
5. **[AKTIF] C4 app shell** — Hilt, Navigation Compose type-safe, settings, onboarding dan akun memakai kontrak/fake. Saat API B dihubungkan, tambahkan `:core:transfer`/`:core:backup` pada app classpath agar Hilt mengagregasi `@HiltWorker` factories.
   - **[AKTIF PR sesi ini]** Perbaikan release R8 (`android.nonFinalResIds=true`) + `:core:testing:testDebugUnitTest` di CI (issue #8 permintaan A).
6. **[BELUM] C4 layar MUST** — drive, detail, transfers, player, channels/bot, cache, settings; backup/torrent/sync SHOULD.
7. **[BELUM] G3/G4 integrasi** — ganti fake ketika kontrak A/B tersedia, debug APK, test E2E, cek manifest/ABI.
8. **[BELUM] C7 release/hardening** — skrip lintas platform, R8, artifact release, signing, ukuran/composition, benchmark dan soak test.
9. **[BELUM] Dokumen akhir** — architecture, build/fallback, test/performance/limitations/licensing/status gabungan.

## LANGKAH BERIKUTNYA

PR sesi ini: `gradle.properties` `android.nonFinalResIds=true` (memperbaiki `:app:minifyReleaseWithR8` gagal di main) dan `:core:testing:testDebugUnitTest` di `scripts/ci-verify.sh`. Setelah CI hijau dan merge, cek run push `main` agar job `Main release artifact` lulus, lalu mulai C4 app shell (Navigation Compose type-safe + Hilt + layar onboarding/akun/drive/settings di atas fake lokal). Sandbox tetap tanpa JDK/Android SDK; CI adalah bukti build.
