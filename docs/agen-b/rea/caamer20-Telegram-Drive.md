# REA: caamer20/Telegram-Drive

- Commit: `e73f676f09a9e8ad6c406050ecdedb63770557d5`
- Lisensi: GPL-3.0; Rust/TypeScript/Tauri. Tidak menyalin.

## Temuan terverifikasi

- `app/src-tauri/src/resumable_upload.rs:1-47`: checkpoint confirmed parts, resume hanya bila source digest masih sama; bila Telegram tidak lagi punya parts atau digest berubah, restart aman. Ada batas umur sesi upload dan throttled checkpoint.
- `app/src-tauri/src/crypto/envelope/range.rs:5-32`: plaintext range dipetakan ke record ciphertext yang utuh; caller memverifikasi record lalu memangkas plaintext. Overflow dan range invalid ditolak.
- `app/src-tauri/src/multipart/download.rs`, `tests/native_e2e/multipart_download.rs`: jalur download part paralel dan e2e.
- `workspace/cache_core.rs`, `device_cache.rs`, `envelope_cache.rs`: cache dengan domain per jenis dan metadata envelope; pemisahan cache penting untuk mencegah plaintext/metadata tercampur.

## Aplikasi B

Gunakan sebagai referensi desain: batasan range pada plaintext, autentikasi sebelum expose bytes, verifikasi checksum ketika resume. Implementasi Kotlin clean-room dan menunggu `ChunkCodec`/`rangeToParts` A.
