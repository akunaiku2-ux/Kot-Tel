# REA: tgdrive/teldrive

- Commit: `2e8a57a98a1f87dc9b8501a306a8410b45c3b365` (shallow clone, 2026-12-15)
- Lisensi: GitHub API `NOASSERTION`; repo clone tidak punya LICENSE. **Tidak menyalin kode.**
- Bahasa (API): Go, TypeScript, TypeSpec. Stack: Go API, PostgreSQL/sqlc, gotd MTProto, TypeScript web UI.

## Temuan terverifikasi

- Upload pipeline memisahkan batas metadata/Telegram (`internal/transfer/upload.go:38-46`): claim part, renew lease, store/fail dengan lease token. Checksum opsional/required diverifikasi sebelum part dipublish (`:106-140`, `:216-249`); retry claim mengembalikan part existing bila checksum/size match (`:256-304`). Pelajaran: ledger idempotensi harus tahan crash dan konflik lease tidak boleh dianggap sukses.
- Downloader memiliki `DownloadRequest(offset,length)` dan reader Reader/ReaderAt/Seeker (`internal/transfer/download.go:58-80`); perencanaan segment lintas part berada di `:468+` dan pembacaan part melakukan rentang Telegram di `:439-463`.
- Cache metadata memvalidasi katalog dan encryption key pada cache hit (`internal/transfer/download_cache.go:15-59`), menghindari kebocoran setelah file/key berubah. `OpenRange` memeriksa versi objek (`:75-89`).
- Pool akun download memakai lease per unit kerja dan reuse client (`internal/telegramstore/download_pool.go:19-56`), serta batas parallel/read buffers (`:37-50`). Ini menggarisbawahi bahwa throttling harus lewat botpool A, bukan dikalikan bebas di B.
- `docs/content/docs/configuration/download-cache.mdx` menekankan cache range persisten dan trade-off read-ahead besar terhadap traffic/memory; preset bukan default. `docs/content/docs/advanced/performance.mdx` menegaskan concurrency dikalikan jumlah sesi.

## Aplikasi B

Tiru konsep saja: durable ledger, lease epoch, hash, otorisasi ulang cache hit, backpressure. Bahasa/stack berbeda dan lisensi tidak jelas → seluruh kode Kotlin B ditulis clean-room.
