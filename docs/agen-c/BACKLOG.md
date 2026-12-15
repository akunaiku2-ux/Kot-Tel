# Backlog Agen C

Terakhir diperbarui: 2026-12-15 UTC. Urutan mengacu pada prompt C1–C9; status hanya berubah dengan bukti.

1. **[SELESAI] C-F1 Bootstrap** — PR #1 merged (`63f70d0`), tag `bootstrap-ready`, CI run `49480039773` hijau, issue koordinasi A/B #2/#3.
2. **[SELESAI — PR #4 merged] C5 optimasi CI baseline** — Gradle 9.9.4 + checksum, `--parallel` dengan maksimum dua worker, dan ignore docs-only. Run `49480796657`/`49481389364` hijau; merge commit `eb0797e`.
3. **[SELESAI] C3 riset desain** — coverage, bahasa desain, referensi dan lisensi; tidak ada kode/aset/dependency yang diadopsi.
4. **[SELESAI — PR #6 merged `88c4942`] C2/G2 Design System** — theme/tokens, komponen reusable, preview light/dark, progress-label tests dan empat Compose semantics/UI tests melalui Robolectric.
5. **[SELESAI DI BRANCH C / MENUNGGU MERGE PR #13] C4 shell dan feature screens** — Accounts, Drive, Settings, File Detail, Transfers, Onboarding, Player, Channels, Cache, Backup, Torrent, dan Sync sudah memiliki implementasi C lokal pada feature modules. Backup/Torrent/Sync merupakan preview lokal; transfer controls tetap hard-disabled. Tidak ada Telegram real-service integration atau akses data/index nyata. CI run `49610710687` pada head `55e55b7` lulus build, unit/UI tests, lint/Detekt, ABI/zipalign, dan upload debug APK; release job dilewati pada PR. PR #13 terakhir terlihat OPEN/CLEAN.
6. **[AKTIF] C5 follow-up issue #8: diagnosa resource Gradle CI** — Run Agen A `49614617150` dilaporkan gagal dengan `OutOfMemoryError: Metaspace` di `:core:backup:kspDebugKotlin` dan lint. Run `49615491012` gagal lagi di debug job; anotasi mengarah ke stack lint tetapi tidak mengungkap root cause penuh, dan unduhan job log dari sandbox berakhir EOF. Perubahan C pada branch menambah CI-only metaspace override (`1280m`), mempertahankan seluruh task build/test/ktlint/Detekt dengan satu worker, memisahkan `:app:lintDebug` ke invocation satu worker, dan memperkaya diagnosis task/root cause. Regression tests reporter serta static checks lulus lokal; perubahan ini **belum** diverifikasi GitHub Actions. Tidak ada coverage yang sengaja dihilangkan.
7. **[TERTUNDA — KONTRAK/SERVICE REVIEW] G3/G4 integrasi** — PR Agen A #9 sudah merged; PR B #10 masih OPEN. Integrasi C menunggu review kontrak A/B dan service API yang benar-benar tersedia. Sampai itu selesai, pertahankan fakes/previews lokal, jangan hubungkan Telegram nyata, dan jangan aktifkan transfer actions.
8. **[BELUM] C7 release/hardening** — validasi release berulang, artifact/signing, ukur ukuran/komposisi, benchmark/soak, serta hardening yang masih relevan. Main release pernah menghasilkan APK unsigned; tidak ada klaim signing sampai secrets/keystore tersedia.
9. **[BELUM] C9 dokumen akhir** — rangkum arsitektur, build/fallback, verifikasi, performa, limitasi, lisensi, dan keputusan lintas agen.

## Langkah berikutnya

1. Selesaikan review static patch CI Metaspace, push hanya ke branch sesi `arena/39a0d7b2-kot-tel`, lalu evaluasi full CI PR #13. Jangan menyebut mitigasi berhasil sebelum ada run hijau; jika gagal, pertahankan seluruh coverage dan gunakan reporter/log yang sudah diperbaiki untuk menemukan root cause.
2. Koordinasikan Agen A terkait run terbaru PR #14: run `49616676753` gagal pada compile test `RoomPrototypeDatabaseTest.kt` (A-owned), bukan pada check C yang sedang disiapkan. Jangan mengedit file atau branch A/B.
3. Lanjutkan C7 dan dokumen akhir secara independen. G3/G4 tetap menunggu kontrak A/B yang direview serta services; jangan mengaktifkan aksi atau koneksi riil sebelum tersedia.
