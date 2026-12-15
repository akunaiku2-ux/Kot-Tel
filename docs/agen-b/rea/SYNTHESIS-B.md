# Sintesis B REA — keputusan desain lintas referensi

Tanggal 2026-12-15 UTC. Berdasar 5 repo wajib; rinciannya di `COVERAGE.md` dan lima catatan repo. Semua poin berikut adalah sintesis perilaku, bukan kode salinan.

## Pola yang berulang dan akan dipakai

1. **Antrian durable, eksekutor bisa diulang.** Status job, parts, attempt, source fingerprint, dan resume checkpoint perlu DB; Android Worker/Service hanyalah eksekutor yang dapat dihentikan. Setiap operasi part idempotent dan checksum diverifikasi sebelum disimpan (`teldrive`, `TeleDrive`, `CloudGallery`, `Telegram-Drive`).
2. **Range sebagai kontrak end-to-end.** Pemutar eksternal mengirim `Range`; server loopback memetakan offset file → part Telegram → chunk crypto, menegakkan 206/416 dan `Content-Range`. Open/seek dapat membatalkan fetch lama. Cocokkan HEAD/GET dan range suffix (`TeleDrive`, `telegrive`, `Telegram-Drive`).
3. **Satu sumber baca per sesi.** Player dapat mengirim request paralel; source bersama dengan lock/refcount menghindari transfer yang sama berulang. Token random per sesi membatasi akses ke plaintext loopback (`TeleDrive`, `telegrive`).
4. **Cache merupakan kebijakan, bukan filesystem sementara yang tak terkendali.** LRU + max byte + free-space margin + TTL, jangan evict entry sedang dipakai; cek otorisasi dan versi setelah cache hit (`teldrive`, `telegrive`).
5. **Backup harus beraturan dan teruji sebagai fungsi murni.** Filter include/exclude, wifi/metered, incremental fingerprint, retention, retry cap; WorkManager untuk jadwal persisten (`telegrive`, `CloudGallery`).
6. **Semua concurrency dikalikan antar-sesi.** Satu semaphore global/per account A, buffers bounded, backpressure, no busy loops, obey FLOOD_WAIT. Tidak boleh menghindari rate limit.

## Keputusan yang ditolak

- `runBlocking` di adapter Media3 (terlihat pada TeleDrive) → tidak dipakai di main thread; DataSource adapter memakai cancellable bridge terbatas.
- Read-ahead 16 MiB mobile / 384 MiB disk cache (contoh telegrive/teldrive) → terlalu agresif untuk perangkat 8 GB; B membatasi 4 MiB per sesi dan concurrency.
- String status bebas di DB (CloudGallery) → sealed enum + transition table.
- Kode GPL/NOASSERTION → clean-room; Apache-2.0 boleh dipelajari tapi tak ada potongan disalin.

## Gap referensi → repo TG Cloud

Tidak ada kontrak A v0 saat REA dimulai. Karena itu B menyediakan `TransferGateway`, `PartRangeSource`, `DrivePort` internal + fake, lalu adaptor setelah A kontrak v0 masuk main. Cache LRU fisik disimpan di `cache.db`/files directory, transfer+parts di `transfer.db`, backup rules/history di `backup.db`.

## Penerapan berurutan

B-G2: fake upload/download crash resume + Range; B-G3: tes modul/ktlint/detekt/debug APK; B-G4: MUST B3-B8 & player seek/resume; B-G5: crash/reboot/network/low memory & pengukuran perangkat. Status setiap gerbang tidak dinaikkan tanpa bukti.
