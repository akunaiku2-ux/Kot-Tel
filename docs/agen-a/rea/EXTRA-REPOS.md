# EXTRA-REPOS — koordinasi REA A/B/C

Tanggal: 2026-12-15 UTC. Batas master prompt U11/A2: **maksimum enam repo tambahan gabungan seluruh agen**.

## Repo yang diterima untuk REA A

| # | Repo | Fokus yang tidak tertutup oleh lima repo wajib | Lisensi di commit yang dipin | Keputusan |
|---:|---|---|---|---|
| 1 | `tdlib/td` — `ba53e6aefe05047ca11c476bfad519c5d580e7d5` | Binding resmi TDLib, Java/JNI dan contoh Android; baseline perilaku API/callback | Boost Software License 1.0 (`LICENSE_1_0.txt`) | **Masuk.** Wajib untuk baseline TDLib resmi. |
| 2 | `tdlibx/td` — `77439c09d316e17a55a1e6a490c537084380288a` | Wrapper Java/JNI/Android yang dapat dipakai dari Kotlin; artifact Android dan ABI | Apache-2.0 wrapper; TDLib native code memiliki ketentuan upstream sendiri | **Masuk.** Kandidat binding Android pembanding; tidak dipilih untuk diadopsi. |
| 3 | `tdlight-team/tdlight-java` — `e1a240e00a03b8867b1fbbb5c326ee6e194b4eae` | Binding Java TDLight/JTDLib, auth helper, native classifier dan client lifecycle | LGPL-3.0 untuk TDLight Java; TDLib mempunyai lisensi terpisah | **Masuk.** Perlu pembatasan platform/lisensi dievaluasi bila dibahas lagi. |
| 4 | `td-kmp/tdlib-kmp` — `c0d11947f3d1987316d9087f81eb1fbc378dcd43` | Binding Kotlin coroutine typed, native receiver, multi-client dispatch, ABI archive pipeline | Boost Software License 1.0 | **Masuk.** Kandidat KMP baru; versi/JDK/ABI tidak cocok dengan target sekarang. |
| 5 | `Telegram4J/Telegram4J` — `62691820bf9766ec6ff6cd2d11bdda4502101aea` | Pembanding MTProto murni JVM/Java, independen dari TDLib | Apache-2.0 | **Masuk, terbatas.** Metadata, README, daftar source dan issue/PR saja; internals belum dibaca. |

## Slot dan koordinasi lintas agen

| Candidate / slot | Status | Alasan |
|---|---|---|
| Repo tambahan keenam | **Kosong** | Lima repo A sudah dipin. Tidak menambah repo hanya untuk memperbesar inventaris. |
| Rclone Telegram / storage adapters | Tidak di-clone sebagai extra | Teldrive sudah memakai protocol/storage adapter dan mencakup kebutuhan transfer utama; daftar file kandidat tidak mengalahkan batas enam. |
| Repo UI (Orion-Store, Rhythm, Compose samples, Material kit, dan lainnya) | Di luar extra A | Pemilik REA UI adalah C; tidak dihitung sebagai clone A baru. |
| Kandidat baru dari B/C | Belum tercatat di checkout | Pada tanggal pemeriksaan, issue koordinasi #2/#3 hanya mengumumkan bootstrap dan inbox tidak memiliki pesan daftar extra. Ini hanya status workspace yang diperiksa, bukan klaim bahwa tidak ada repo lain di luar repo. Koordinator sebaiknya menambahkan entri sebelum siapa pun mengambil slot keenam. |

**Jumlah yang dipakai A: 5/6.** Tidak ada keputusan binding final atau adopsi kode dari repo tambahan. Semua `.refs/` tetap ignored dan tidak dikomit.

## Status lisensi / clean-room

- GPL-3.0: `telegrive`, `CloudGallery`, `Telegram-Drive`. Tidak menyalin source, struktur kreatif, atau tes; hanya mencatat ide/perilaku yang dapat diobservasi dan merancang ulang secara mandiri.
- `teldrive` tidak memiliki root license file pada commit yang dipin; status hak penggunaan source tidak jelas. Tidak menyalin.
- Boost: official TDLib dan tdlib-kmp; Apache-2.0: tdlibx wrapper dan Telegram4J; LGPL-3.0: TDLight Java. Lisensi transitive/native tetap perlu pemeriksaan terpisah sebelum dependensi atau binary dipakai.
- Tidak ada source dari repo referensi yang disalin ke repo utama.

Bukti commit/lisensi dan batas pembacaan: `COVERAGE.md` serta masing-masing `docs/agen-a/rea/<repo>.md`.