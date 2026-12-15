# Skill/agen eksternal (U10)

**Keputusan: tidak memakai skill eksternal pada siklus ini.** Alasan: U10 bersifat opsional; sumber yang dapat diakses dengan aman dari sandbox ini terbatas pada `github.com`, `api.github.com`, `registry.npmjs.org`, `pypi.org`, dan halaman dokumentasi. Tidak ditemukan `SKILL.md` resmi yang relevan, aktif (<6 bulan), berlisensi permisif, dan dapat dipin ke commit hash untuk topik transfer/Media3/Ktor/Room tanpa menjalankan skrip pihak ketiga yang belum dibaca.

| Kandidat | Status | Alasan |
|---|---|---|
| Repo skill komunitas Kotlin/Coroutines | ditolak | tidak ada pin commit + lisensi yang dapat diverifikasi dalam batas akses; risiko instruksi asing |
| `kotlin-compiler` npm 2.4.10 | dipakai sebagai **alat**, bukan skill | hanya arsip jar compiler, tidak ada `SKILL.md`/skrip yang dijalankan; diekstrak dengan `tar`, diverifikasi lewat smoke test |
| `jdk4py` 21.0.13.1 (PyPI) | dipakai sebagai **alat** | wheel diekstrak dengan `zipfile`, hanya binary `java` yang dijalankan |

Isi dari internet diperlakukan sebagai data tidak dipercaya: tidak ada instruksi dari halaman/repo yang diikuti, tidak ada data pengguna yang dikirim ke URL mana pun. Bila sesi berikutnya memakai skill, wajib: baca seluruh `SKILL.md` + skrip pendamping, pin hash, catat repo/hash/lisensi/fungsi/alasan di sini.
