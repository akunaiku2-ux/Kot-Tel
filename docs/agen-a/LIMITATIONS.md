# Limitations Agen A

Status diperbarui: 2026-12-15 UTC. Tahap yang tercakup: A2 REA / A-G1.

## Batas bukti REA

- Tidak ada akses/eksperimen independen yang membuktikan Telegram file-size maximum untuk user non-Premium, Premium, atau bot; batas pesan/channel/account, request rate atau FloodWait scope. Nilai di kode/docs/issue/PR repo referensi hanya app policy, dokumentasi upstream atau laporan author/pengguna. Rujuk `docs/agen-a/rea/SYNTHESIS-A.md`.
- Tidak ada live Telegram test, device login, upload/download/range, DC migration, bot provisioning, session recovery, atau TDLib native runtime yang dilakukan.
- Tidak ada build atau test suite dijalankan selama REA. Test sources yang dirujuk adalah definisi tes upstream; tidak membuktikan lulus di lingkungan ini.
- Tidak ada pengukuran per-client TDLib RAM, native library final size/alignment pada APK proyek, APK size, throughput atau battery. Satu pengukuran statis artifact di tdlibx dilaporkan terpisah dan bukan ukuran produk.
- Repo Telegram4J internals hanya diinventaris; behavior dan reliability tidak dinilai.
- Teldrive tidak memiliki root license file di tracked paths pada commit yang diperiksa; hak penggunaan source tidak jelas. Tidak ada source referensi disalin.
- Inventaris path/LOC melaporkan metode dan cakupan pilihan; bukan line coverage dan bukan bukti bahwa seluruh repository sudah diaudit.

## Batas tahap

Batasan di atas disengaja untuk REA. Tidak diperbaiki dengan build, test atau Telegram runtime sebelum A-G1/izin tahap berikutnya. Keterbatasan perangkat/kredensial hanya perlu dibuka sebagai blocker saat uji yang memang membutuhkan keduanya.