# Catatan lisensi Agen B (U11)

Diperiksa 2026-12-15 UTC SEBELUM mempelajari kode. Repo referensi di-clone ke `.refs/` (di-ignore, tidak pernah di-commit). Hash commit ada di `rea/COVERAGE.md`.

| Repo | Lisensi (GitHub API `license.spdx_id`) | Keputusan |
|---|---|---|
| `tgdrive/teldrive` | `NOASSERTION` (tidak ada berkas LICENSE pada clone) | **DILARANG menyalin kode.** Hanya perilaku yang didokumentasikan; implementasi clean-room |
| `Mahmud0808/TeleDrive` | `Apache-2.0` | boleh dipelajari; potongan kecil boleh disalin dengan atribusi — **siklus ini tidak menyalin kode**, hanya ide + kutipan path/baris untuk bukti |
| `daveragos/telegrive` | `GPL-3.0` | **DILARANG menyalin kode**; clean-room |
| `AKS-Labs/CloudGallery` | `GPL-3.0` (juga ada `LICENSE-APACHE-2.0.md`, status ganda tidak jelas) | diperlakukan sebagai GPL: **DILARANG menyalin** |
| `caamer20/Telegram-Drive` | `GPL-3.0` | **DILARANG menyalin kode**; clean-room |

## Yang diambil (ide/perilaku, bukan kode)

- [TERVERIFIKASI-KODE] Pola token acak di URL loopback + bind 127.0.0.1 + satu sumber bersama untuk banyak koneksi: `Mahmud0808/TeleDrive/desktop/src/main/kotlin/.../MediaStreamServer.kt:17-45,63-85` dan `daveragos/telegrive/lib/features/player/data/stream_server.dart:18-40,110-120`.
- [TERVERIFIKASI-KODE] Pemeriksaan otorisasi/katalog tetap dilakukan saat cache hit; ETag menyertakan identitas kunci: `tgdrive/teldrive/internal/transfer/download_cache.go:15-64`.
- [TERVERIFIKASI-KODE] Claim part + lease + checksum SHA-256 sebelum commit katalog: `tgdrive/teldrive/internal/transfer/upload.go:38-46,106-140,256-304`.
- [TERVERIFIKASI-KODE] Status antrian disimpan di Room + WorkManager sebagai eksekutor ber-FGS: `Mahmud0808/TeleDrive/android/.../TransferQueueWorker.kt:29-73`, `AKS-Labs/CloudGallery/.../UploadQueue.kt:8-30`.
- [TERVERIFIKASI-KODE] Kebijakan cache "jangan hapus saat transfer berjalan", anggaran ruang, umur entri: `daveragos/telegrive/lib/features/space/data/cache_janitor.dart:15-100`.
- [TERVERIFIKASI-KODE] Aturan backup murni (metered / kuota / jenis) diuji terpisah: `daveragos/telegrive/lib/features/backup/data/backup_rules.dart:16-50`.

Semua implementasi di `core/*/src/main/kotlin/app/tgcloud/**` ditulis ulang dari nol dalam Kotlin oleh Agen B. Tidak ada potongan kode GPL/NOASSERTION yang disalin.

## Dependensi pustaka (untuk penggabungan C)

| Pustaka | Lisensi | Catatan |
|---|---|---|
| Ktor Server CIO | Apache-2.0 | server loopback |
| OkHttp / MockWebServer | Apache-2.0 | `:core:fetch`, tes |
| AndroidX Room / WorkManager / Media3 / Hilt | Apache-2.0 | AndroidX |
| kotlinx-coroutines | Apache-2.0 | Flow/StateFlow |
| jlibtorrent / libtorrent | binding FrostWire + libtorrent BSD | **belum dipakai**; verifikasi tiap artefak sebelum integrasi |
| TDLib (milik A) | Boost Software License 1.0 | perhatikan saat A mengintegrasikan |
