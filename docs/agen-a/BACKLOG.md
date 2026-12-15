# Backlog Agen A

Diperbarui: 2026-12-15 UTC. A2 REA telah didokumentasikan; scope siklus ini tidak mencakup kode aplikasi.

## A2 / A-G1 — selesai pada branch/PR #9

1. **[SELESAI] Coverage** — `rea/COVERAGE.md`, path-level status/inventaris 10 repo.
2. **[SELESAI] Repo summaries** — lima wajib + lima kandidat di `rea/<repo>.md`; catatan modul di `rea/<repo>/*.md`.
3. **[SELESAI] Deep Teldrive** — `rea/teldrive-botpool.md`.
4. **[SELESAI] Synthesis** — `rea/SYNTHESIS-A.md`; tidak ada Telegram limits/runtime yang independen-terverifikasi.
5. **[SELESAI] Handoffs** — `rea/FOR-B.md`, `rea/FOR-C.md`; issue #3 dan #2 dikomentari.
6. **[SELESAI] Extra repo coordination** — `rea/EXTRA-REPOS.md`, 5/6 slot A dipakai.
7. **[SELESAI] A-G1 static review** — 35 Markdown, 16 artifact wajib, 362 line citations, 38 explicit pins, 0 local-link/placeholder/whitespace error.
8. **[SELESAI] PR docs** — commit `d604620b768db5a88489f9d0052d88ecb06530e7`, PR #9 open dan mergeable. `gh pr checks 9` tidak melaporkan checks (docs-only path filtering); tidak mengklaim CI lulus.

## Tahap berikutnya

9. **[NEXT, BELUM DIMULAI] A3 Contract v0 + Fake** — setelah jalur dokumentasi A-G1 ini disimpan/ditangani. Definisikan API/model Telegram/botpool/chunk/DB/security/index/sync dan fakes; gunakan `DECISION_LOG.md` untuk keputusan binding hanya setelah bukti tambahan.
10. **[BELUM] A4/A5** — database → chunk → TDLib/auth → botpool → index/sync/security dengan tests sesuai master prompt.
11. **[BELUM / bergantung kredensial/perangkat] Uji runtime** — akun/bot/channel khusus test, device ARM64/native, FLOOD_WAIT dan RAM. Jangan pakai akun produksi untuk beban.
12. **[BELUM] Dokumen final Agent A** — contracts, architecture, limitations, performance, license notes, need-from-user dan status/backlog lengkap.

## LANGKAH BERIKUTNYA

PR #9 saat ini docs-only dan tidak memiliki status checks yang dilaporkan. Tidak menjalankan build/test/Telegram runtime experiment. Branch tetap `arena/721ff746-kot-tel`; jaga `M gradlew.bat` unstaged dan jangan menyentuh `.refs/`.