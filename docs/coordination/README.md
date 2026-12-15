# Koordinasi agen A/B/C

## Kepemilikan

Rincian aturan adalah U2–U5 di master prompt. A memiliki data/Telegram dan kontrak dasar; B memiliki transfer/media dan boleh bergantung pada A; C memiliki UI, build, CI dan boleh bergantung pada A/B. Agen tidak mengedit wilayah agen lain kecuali prosedur `cross-fix` U2 terpenuhi.

## Siklus kerja

1. `git fetch origin`; sinkronkan informasi `main` tanpa mengubah branch kerja.
2. Baca issue dan inbox penerima di `docs/coordination/inbox/<a|b|c>/`, serta status agen lain jika tersedia.
3. Gunakan GitHub Issues untuk `contract-request`, `contract-change`, `blocker`, atau `info`; inbox sebagai fallback, satu file per pesan.
4. PR memakai prefiks `[A]`, `[B]`, `[C]`; tidak ada push langsung ke `main`; squash setelah CI hijau.
5. Perubahan dependency lintas bagian version catalog hanya boleh dilakukan pemilik bagian tersebut.

## Bootstrap build

- `./gradlew help` — evaluasi struktur.
- `./gradlew :app:assembleDebug` — APK debug awal.
- `./gradlew check ktlintCheck detekt` — tes/kualitas.
- `./scripts/verify-deps.sh` — arah ketergantungan proyek.
- Rincian modul/pola API dijabarkan pada dokumen kontrak Agen A dan B saat tersedia.

Inbox belum berisi pesan ketika bootstrap dimulai; status agen A/B juga belum tersedia pada repository ini.
