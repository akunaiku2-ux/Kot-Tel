# Backlog Agen A

Diperbarui: 2026-12-15 UTC. Scope siklus sekarang A2 REA dan gate A-G1; tidak ada aplikasi yang ditulis.

## A2 / A-G1

1. **[SELESAI] Coverage** — `rea/COVERAGE.md`, path-level status/inventaris 10 repo.
2. **[SELESAI] Repo summaries** — lima wajib + lima kandidat di `rea/<repo>.md`; catatan modul di `rea/<repo>/*.md`.
3. **[SELESAI] Deep Teldrive** — `rea/teldrive-botpool.md`.
4. **[SELESAI] Synthesis** — `rea/SYNTHESIS-A.md`, termasuk tabel limit/perilaku Telegram yang belum independen-terverifikasi.
5. **[SELESAI] Handoffs** — `rea/FOR-B.md` dan `rea/FOR-C.md`.
6. **[SELESAI] Extra repo coordination** — `rea/EXTRA-REPOS.md`, 5/6 slot tambahan A dipakai.
7. **[SELESAI — gate docs lulus] A-G1 static verification** — 35 Markdown; 16 artifact wajib; 362 path/line citations diperiksa; 38 explicit commit pins cocok; links/placeholders/whitespace 0 error; no build/test/Telegram runtime ran.
8. **[AKTIF] Docs-only PR + coordination** — stage only docs/agen-a, preserve `gradlew.bat`, commit/push current branch, open PR, then comment on issues #3 and #2 with B/C handoff.

## Sesudah gate (di luar batas A2 siklus ini)

9. **[BELUM — tahap berikutnya] A3 Contract v0 + Fake** — hanya setelah A-G1 lulus; kontrak domain/Telegram/botpool/chunk/database/security/index/sync dan `:core:testing`.
10. **[BELUM] A4/A5** — implement database → chunk → TDLib/auth → botpool → index/sync/security sesuai A9/master prompt; binding hanya dipilih setelah evidence/decision log.
11. **[BELUM / bergantung kredensial/perangkat] Uji runtime** — akun/bot/channel khusus test, device ARM64/native, batas FLOOD_WAIT dan per-client RAM. Dilarang menggunakan akun produksi untuk load.
12. **[BELUM] Dokumen wilayah akhir** — contracts, architecture, decision, limitations, performance, license notes, need-from-user dan status/backlog.

## LANGKAH BERIKUTNYA

Selesaikan item 8 saja dalam siklus ini. Jangan menjalankan build/test/Telegram runtime experiment pada tahap REA; jangan mengubah B/C/Gradle root; jangan menyentuh `.refs/` dalam staging.