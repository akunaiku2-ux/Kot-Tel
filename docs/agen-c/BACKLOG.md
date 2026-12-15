# Backlog Agen C

Urutan berdasarkan prompt C1–C9; status berubah setelah ada bukti.

1. **[AKTIF] C-F1 Bootstrap** — lengkapi skeleton, validasi, commit/push, PR, CI hijau, merge, tag `bootstrap-ready`, issue info A/B.
2. **[BELUM] C5 Optimasi CI** — review workflow aktual, validasi action pins/cache/pemicu/artifacts/permissions, PR terpisah setelah bootstrap.
3. **[BELUM] C3 Riset desain** — akses seluruh sumber wajib; simpan coverage/ref notes, DESIGN_LANGUAGE, lisensi.
4. **[BELUM] C2 / G2 Design System** — token, theme, komponen M3E verified, previews/semantics tests.
5. **[BELUM] C4 app shell** — Hilt, Navigation Compose type-safe, settings, onboarding dan akun memakai kontrak/fake.
6. **[BELUM] C4 layar MUST** — drive, detail, transfers, player, channels/bot, cache, settings; backup/torrent/sync SHOULD.
7. **[BELUM] G3/G4 integrasi** — ganti fake ketika kontrak A/B tersedia, debug APK, test E2E, cek manifest/ABI.
8. **[BELUM] C7 release/hardening** — skrip lintas platform, R8, artifact release, signing, ukuran/composition, benchmark dan soak test.
9. **[BELUM] Dokumen akhir** — architecture, build/fallback, test/performance/limitations/licensing/status gabungan.

## LANGKAH BERIKUTNYA

Bootstrap file masih belum seluruhnya divalidasi. Java/SDK tidak tersedia, sehingga jika CI pertama gagal, lihat run log dan perbaiki konfigurasi build (tanpa mengklaim build sukses lokal). Lanjutkan nomor 1 dari STATUS.md; setelah C-F1 merged, jangan berhenti, ambil nomor 2.
