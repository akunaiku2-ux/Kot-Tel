# REA: daveragos/telegrive

- Commit: `ff6e448425e2beddd60833458963ae0be01b7d6c`
- Lisensi: GPL-3.0; bahasa utama Dart; Flutter/Riverpod + TDLib. **Clean-room, tanpa salin kode.**

## Temuan terverifikasi

- `lib/features/player/data/stream_server.dart:18-40`: loopback + random token; shared source berbeda token untuk external player. `:41-120` punya refcount per reader dan grace cancel; read-ahead mobile 16 MiB (`:101-106`) dianggap terlalu besar untuk RAM sasaran B.
- `:235-279`: parse `bytes=` dan return 416 + `Content-Range: bytes */size`, 206, `Accept-Ranges`, HEAD. `:296+` streaming melintasi part.
- `test/stream_server_test.dart:194-348`: tes local server, range lintas part, HEAD/whole/tail, token invalid, idle close, cancellation.
- `lib/features/backup/data/backup_rules.dart:16-50`: backup allowance pure function berdasarkan metered/Wi-Fi, kuota, foto/video; matriks mudah diuji.
- `lib/features/space/data/cache_janitor.dart:15-100`: janitor harian, menghindari penghapusan saat transfer berjalan, kebijakan lebih agresif saat storage rendah, mempertahankan file baru.
- `test/backup_scan_plan_test.dart:188-332`: fake clock / incremental scan scheduling.

## Aplikasi B

Kita mengambil kebutuhan perilaku, bukan implementasi GPL: parser Range ketat, scheduler scan dengan `TimeSource`, dan eviction yang mengecualikan cache aktif.
