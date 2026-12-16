# Kebutuhan UI lintas agen

Saat bootstrap dimulai, kontrak Agen A/B belum tersedia dan kebutuhan API belum dipetakan. Screen C-owned kini sudah diimplementasikan sebagai UI lokal/demo; catatan di bawah menjadi checklist mapping untuk G3/G4, bukan alasan untuk menyambungkan layanan sebelum kontrak dan services direview.

## Batas saat ini

- Shell/screens memakai local fakes dan sample data. Tidak ada koneksi Telegram nyata, auth, fetch, atau indexing.
- Backup/Torrent/Sync tetap inert preview; tidak membaca/menulis file atau index, tidak memparse link dan tidak memulai download.
- Transfer controls tetap disabled sampai kontrak B dan service/controller tersedia.
- Jangan ubah/mengonsumsi implementasi A/B tanpa meninjau kontrak, ownership, lifecycle, error semantics, dan security boundary terlebih dahulu.

## Mapping yang perlu ditinjau sebelum integrasi

- **Drive / File Detail:** status file/folder/search, paging, refresh/cancel, missing/deleted, permission, dan error model.
- **Onboarding / Accounts:** auth/account lifecycle, state konfigurasi Telegram, cooldown, penyimpanan kredensial aman, serta cancel/clear behavior.
- **Transfers:** queue state, progress, cooldown countdown, pause/resume/prioritize/cancel, error/retry, dan ownership action oleh service B.
- **Player:** `PlaybackSource`, buffering/error/retry lifecycle, media ownership, dan izin akses.
- **Channels / bot pool:** health/availability, account selection, cooldown, profil kecepatan konservatif, dan pembatalan.
- **Cache / Backup / Sync:** state index/cache lifecycle, izin dan storage target, scheduling/cancel, recovery/error, serta operasi yang aman di background.

Setelah kontrak A/B dan service API direview, catat endpoint/interface konkret, state mapping, pemilik callback, serta test integration yang disepakati sebelum mengubah local preview.
