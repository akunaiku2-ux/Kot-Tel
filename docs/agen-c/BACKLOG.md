# Backlog Agen C

Terakhir diperbarui: 2026-12-15 UTC. Urutan mengacu pada prompt C1–C9; status hanya berubah dengan bukti.

1. **[SELESAI] C-F1 Bootstrap** — PR #1 merged (`63f70d0`), tag `bootstrap-ready`, CI run `49480039773` hijau, issue koordinasi A/B #2/#3.
2. **[SELESAI — PR #4 merged] C5 optimasi CI baseline** — Gradle 9.9.4 + checksum, `--parallel` dengan maksimum dua worker, dan ignore docs-only. Run `49480796657`/`49481389364` hijau; merge commit `eb0797e`.
3. **[SELESAI] C3 riset desain** — coverage, bahasa desain, referensi dan lisensi; tidak ada kode/aset/dependency yang diadopsi.
4. **[SELESAI — PR #6 merged `88c4942`] C2/G2 Design System** — theme/tokens, komponen reusable, preview light/dark, progress-label tests dan empat Compose semantics/UI tests melalui Robolectric.
5. **[SELESAI DI BRANCH C / MENUNGGU MERGE PR #13] C4 shell dan feature screens** — Accounts, Drive, Settings, File Detail, Transfers, Onboarding, Player, Channels, Cache, Backup, Torrent, dan Sync sudah memiliki implementasi C lokal pada feature modules. Backup/Torrent/Sync merupakan preview lokal; transfer controls tetap hard-disabled. Tidak ada Telegram real-service integration atau akses data/index nyata. CI run `49610710687` pada head `55e55b7` lulus build, unit/UI tests, lint/Detekt, ABI/zipalign, dan upload debug APK; release job dilewati pada PR. PR #13 terakhir terlihat OPEN/CLEAN.
6. **[AKTIF — full C CI lulus] C5 follow-up issue #8: diagnosa resource Gradle CI** — Run A `49614617150` melaporkan `OutOfMemoryError: Metaspace` di `:core:backup:kspDebugKotlin` dan lint; run `49615491012` gagal di fase lint, dan run terbaru A `49618565838` kembali mengungkap OOM Metaspace di Android lint (`LintCliClient`). Perubahan C `c4e75d4` memberi invocation CI metaspace 1280 MiB, satu worker untuk seluruh build/test/ktlint/Detekt, lint terpisah satu worker yang tetap selalu berjalan, dan failure diagnostics yang lebih lengkap. **Run C `49618097842` lulus seluruh Debug build/tests/lint, Detekt, ABI/zipalign, dan upload APK dalam 7m15s**; release job dilewati karena PR. Ini memvalidasi konfigurasi penuh pada branch C, tetapi belum memvalidasi tambahan A-owned tests dari PR #14 yang masih terpisah. Tidak ada coverage yang sengaja dihilangkan.
7. **[TERTUNDA — KONTRAK/SERVICE REVIEW] G3/G4 integrasi** — PR Agen A #9 sudah merged; PR B #10 masih OPEN. Integrasi C menunggu review kontrak A/B dan service API yang benar-benar tersedia. Sampai itu selesai, pertahankan fakes/previews lokal, jangan hubungkan Telegram nyata, dan jangan aktifkan transfer actions.
8. **[BELUM] C7 release/hardening** — validasi release berulang, artifact/signing, ukur ukuran/komposisi, benchmark/soak, serta hardening yang masih relevan. Main release pernah menghasilkan APK unsigned; tidak ada klaim signing sampai secrets/keystore tersedia.
9. **[BELUM] C9 dokumen akhir** — rangkum arsitektur, build/fallback, verifikasi, performa, limitasi, lisensi, dan keputusan lintas agen.

## Langkah berikutnya

1. Selesaikan review static patch CI Metaspace, push hanya ke branch sesi `arena/39a0d7b2-kot-tel`, lalu evaluasi full CI PR #13. Jangan menyebut mitigasi berhasil sebelum ada run hijau; jika gagal, pertahankan seluruh coverage dan gunakan reporter/log yang sudah diperbaiki untuk menemukan root cause.
2. Koordinasikan Agen A terkait PR #14: run terbaru `49618565838` kembali gagal dengan Metaspace OOM pada Android lint di branch A; run antara `49616676753` sempat gagal compile test A dan sudah terlewati. Rerun #14 setelah patch C tersedia di base branch. Jangan mengedit file atau branch A/B.
3. Lanjutkan C7 dan dokumen akhir secara independen. G3/G4 tetap menunggu kontrak A/B yang direview serta services; jangan mengaktifkan aksi atau koneksi riil sebelum tersedia.
