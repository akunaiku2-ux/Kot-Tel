# Teldrive — bot-pool, channel and flood surface

Referensi: `tgdrive/teldrive@2e8a57a98a1f87dc9b8501a306a8410b45c3b365`. Klasifikasi: `[TERVERIFIKASI-KODE]` kecuali ditandai lain. Tidak ada kode referensi disalin.

## Pemilihan dan lifecycle

- `UploadAwareRunner` mengambil bot upload yang aktif dan tidak sedang backoff dari `ListUploadEligibleBots`. Download memakai maksimum N bot aktif terurut; filter `retry_after` dilakukan **setelah** memilih N pertama, sehingga bot backoff di dalam N meninggalkan celah dan bot setelah N tidak menggantikannya. Download attachment memakai semua bot eligible; `download-bots=0` memakai akun user. `db/queries/channels.sql:145-166`; `internal/botgateway/runner.go:169-203`.
- Load lokal dihitung sebagai jumlah koneksi pekerjaan aktif/lease per ID bot; koneksi idle warm-download tidak dihitung. Pemindaian dimulai dari counter rotasi, mengambil bot dengan beban koneksi terkecil, ties berputar. `internal/botgateway/runner.go:278-314`; `internal/botgateway/selector.go:13-48`.
- Default rotation backend adalah memory; database mode membagikan counter/tie rotation tetapi load yang dipakai selector tetap proses-lokal menurut kode dan PR. `internal/botgateway/runner.go:50-72,278-314`; `[DARI-DOKUMENTASI — klaim maintainer, bukan pengukuran independen]` PR #615 mengakui load lintas instance tidak terlihat.
- Bot token dan sesi Telethon-compatible disimpan sebagai ciphertext dengan purpose terpisah (`bot-token`, `bot-session`); sesi didekodekan ke gotd saat load. `internal/bots/service.go:97-129`; `internal/botgateway/telethon_session.go:30-65`; `internal/secureblob/cipher.go:18-36,51-85`; `internal/botgateway/runner.go:218-263`.

## Eligibility, failure dan retry

- Kode menonaktifkan token bot yang dikenali sebagai revoked; operasi yang belum memanggil callback dapat berpindah ke bot eligible berikutnya. Setelah callback dimulai, ia tidak mengulang operasi pada bot lain karena efek Telegram mungkin sudah terjadi. Kegagalan upload lain dan download gagal sebelum callback menulis `retry_after = now()+30s`; download failure setelah callback tidak otomatis menghukum bot. `internal/botgateway/runner.go:82-127,129-153`; `db/queries/channels.sql:249-276`.
- Default config: limiter on, interval 50 ms, burst 10; ini kebijakan lokal sekitar 20 request/s maksimum steady-state sebelum mempertimbangkan server/API lain, **bukan bukti batas Telegram**. Limiter dibagi per account ID di Factory; login/verifikasi tanpa ID punya limiter sendiri. `internal/config/config.go:47-52`; `internal/telegramstore/factory.go:59-72,261-283`.
- Factory memasang `floodwait.NewSimpleWaiter()` dan retry middleware. Middleware retry hanya menandai daftar kegagalan transport/transient; `telegramRetryDelay` mulai 500 ms dan menggandakan sampai 10 s, dengan jumlah maksimum dari config. `channels.createChannel` dikecualikan karena tidak punya idempotency token menurut komentar kode. Ini kebijakan aplikasi, bukan verifikasi FloodWait Telegram. `internal/telegramstore/factory.go:105-129`; `internal/telegramstore/retry.go:17-34,47-98,120-150`.
- Database query dan tests menyatakan retry/backoff 30 detik untuk bot failure; integration-test source menguji FLOOD_WAIT_5 sebagai contoh error transient dan menyatakan bot dilewati sementara. Test source bukan eksekusi REA ini. `db/queries/channels.sql:259-276`; `internal/botgateway/runner_bot_failure_integration_test.go:191-230`.

## Provisioning dan izin channel

- Menambahkan bot: token diverifikasi, disimpan sebagai ciphertext, lalu pending record diaktifkan sesudah provisioning sukses. Untuk channel yang sudah terdaftar, provisioner meminta satu halaman `PageSize: 200` dan mengundang bot ke setiap baris hasil; tidak ada pagination loop pada path ini. `internal/bots/service.go:97-149,151-224`; `internal/botgateway/provisioner.go:15-43`.
- Channel baru dibuat sebagai broadcast oleh akun user, kemudian bot diberikan `ChangeInfo`, `PostMessages`, `EditMessages`, `DeleteMessages`, `InviteUsers`, dan `PinMessages`. Itu lebih luas dari izin post-only dan merupakan keputusan implementasi upstream. `internal/telegramstore/gotd.go:776-815,896-920`.
- Channel terpilih di-rollover menurut kapasitas `ChannelPartLimit` aplikasi; `ResolveMany` menahan advisory transaction lock dan dapat menempatkan part berbeda pada beberapa channel. Nilai default config 500,000 adalah batas aplikasi, bukan batas pesan Telegram. `internal/channels/service.go:67-118,121-199`; `internal/config/config.go:58-67`.

## Isu/PR sebagai laporan

- Issue #598 melaporkan `FRESH_CHANGE_ADMINS_FORBIDDEN` pada akun/sesi baru dan provisioning job yang menyerah; #596 melaporkan satu kegagalan menghentikan sisa batch. Ini laporan maintainer/pengguna historis, bukan reproduksi independen Agent A: [#598](https://github.com/tgdrive/teldrive/issues/598), [#596](https://github.com/tgdrive/teldrive/issues/596).
- `[DARI-DOKUMENTASI — klaim maintainer]` PR #615 menguraikan per-account limiter dan least-loaded routing; live baseline yang ditulis PR menggunakan deployment lama, bukan hasil pada commit yang dipin. PR #616 menjelaskan revoke/backoff. [#615](https://github.com/tgdrive/teldrive/pull/615), [#616](https://github.com/tgdrive/teldrive/pull/616).
- Issue #645 berisi laporan operator tentang timeout download chunk dari lokasi Singapura walau 13 bot disediakan; issue #639 sebelumnya melaporkan FILE_MIGRATE dan komentar menyebut dev build memperbaikinya. Jangan menyimpulkan angka throughput/behavior sebagai fakta universal: [#645](https://github.com/tgdrive/teldrive/issues/645), [#639](https://github.com/tgdrive/teldrive/issues/639).

## Belum diverifikasi

Tidak ada bot/channel live, rate test, throughput test, DC migration experiment atau test runner yang dijalankan. Klaim issue/PR tetap laporan; default limiter dan 30-second backoff adalah source constants/SQL policy.