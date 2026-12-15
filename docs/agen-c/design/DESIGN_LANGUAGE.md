# Bahasa desain TG Cloud — dasar riset C3

Status: **arah desain sementara untuk C2/G2; fondasi theme dan komponen dasar sedang diterapkan.** Dicatat dari riset informasional 2026-12-15. Nama/identitas merek, palet final, ikon produk dan kebutuhan empty/error state tetap perlu cocok dengan kontrak A/B serta arahan produk. Referensi dan snapshot ada di [`COVERAGE.md`](COVERAGE.md); jangan menyalin kode/aset proyek referensi.

## Prinsip produk

TG Cloud adalah utilitas penyimpanan/transfer yang status pekerjaannya perlu dipercaya. UI harus terasa tenang, cepat dipindai, dan jelas menyatakan **apa yang sedang terjadi, apa dampaknya, dan tindakan berikutnya**. Ekspresif berarti hierarki dan umpan balik yang mudah dipahami, bukan ornamen yang mengganggu konten atau status transfer.

1. **State lebih utama dari dekorasi.** Untuk item, transfer, player dan channel, tampilkan status, progress, ukuran/waktu, serta aksi yang tersedia dengan label tekstual dan ikon yang dapat dikenali. Bedakan loading, kosong, error, offline dan selesai; hindari status yang hanya ditandai warna.
2. **Aksi utama mudah ditemukan.** Tonjolkan satu tindakan dominan per konteks; kelompokkan aksi sekunder/berisiko ke menu atau konfirmasi. Gunakan komponen Material sesuai semantik tombol, seleksi dan navigasi.
3. **Padat namun tidak sesak.** File dan antrean dapat memuat banyak metadata. Gunakan baseline alignment, jarak konsisten, pemisah/tonal surface seperlunya, dan hierarchy title/body/label; jangan membuat setiap baris menjadi kartu tebal.
4. **Tema konsisten, adaptif.** Gunakan semantic Material color roles, bukan warna literal yang tersebar. Sediakan light/dark yang kontras; dynamic color boleh menjadi pilihan bila menjaga keterbacaan serta identitas. Palet brand final belum diputuskan.
5. **Bentuk ekspresif dengan hemat.** Bentuk lebih lembut, emphasized type, warna container atau shape morph boleh membantu fokus/seleksi/feedback. Jangan membuat seluruh kontrol pill atau menerapkan morph sebagai dekorasi berulang.
6. **Motion bermakna dan dapat dikurangi.** Gunakan transisi singkat/spring untuk perubahan state yang menjelaskan sebab-akibat (misalnya reorder atau selection); hindari gerak terus-menerus. Hormati skala animasi/Preferensi aksesibilitas dan sediakan hasil final yang jelas tanpa animasi.
7. **Aksesibilitas adalah bagian visual.** Target sentuh memadai, kontras, scalable text, semantics/content description, urutan fokus/keyboard, state non-warna, dan layout RTL. Uji font scale besar serta TalkBack; jangan mengandalkan gestur saja.
8. **Adaptif menurut ruang, bukan model perangkat.** Pada compact: satu pane dan navigasi yang ergonomis. Pada medium/expanded: pertahankan navigasi sekunder dan tampilkan daftar + detail/preview secara bersamaan bila mendukung tugas. Hormati fold, multi-window, orientasi, dan perubahan ukuran saat runtime.

## Pola penerapan per area

| Area | Hierarki/pola yang disarankan | Dasar |
|---|---|---|
| Drive, pencarian, transfer | Daftar padat dan dapat dipindai; thumbnail hanya bila berguna; nama sebagai fokus; metadata/status sekunder; seleksi batch dengan aksi kontekstual; progress, pause/resume/cancel dan retry terlihat. Di layar luas gunakan list-detail, bukan baris melebar kosong. | Material canonical layouts; Reply/JetNews; state examples Jetchat. |
| Detail file/folder | Detail sebagai pane/halaman yang jelas, dengan metadata dan aksi primer kontekstual. Jangan mengorbankan konteks lokasi/daftar pada layar luas. | Adaptive layout dan Material scaffold. |
| Player/media | Artwork boleh jadi fokus visual; kontrol transport dan progress harus paling jelas, seek/state punya label aksesibel. Pada foldable/tablet sesuaikan posisi artwork/kontrol; jangan mengambil warna cover secara paksa bila merusak kontras. | Jetcaster serta Rhythm (GPL-3.0, inspirasi saja). |
| Channel/bot/account | Status kesehatan/koneksi dan identitas harus dijelaskan dalam teks; aksi destruktif terpisah; form memiliki label, fokus, error dan keyboard yang benar. | Jetchat untuk state/input/focus; M3 components. |
| Cache/settings | Gunakan kategori/section, pilihan satu nilai yang jelas, nilai aktif dan konsekuensi aksi; feedback penghapusan/clear eksplisit. | Komponen M3; Orion hanya inspirasi pengaturan tema/motion, bukan source implementation. |

## Batas API dan pilihan versi

- Material 3 Expressive tetap M3, bukan “M4”. Artikel/release resmi mengonfirmasi sebagian besar API Expressive stabil dalam Compose Material 3 1.5.0; gunakan hanya komponen yang cocok dengan kebutuhan produk.
- Baseline repo saat riset memakai Compose BOM `2026.12.00`; jangan mengganti versi karena hasil riset desain. Ketika mengimplementasikan, periksa mapping BOM dan status API aktual di version catalog, lalu pastikan preview/compile dan test lewat CI.
- Hindari efek blur/shape animation yang mahal atau mengurangi keterbacaan sebagai default. Gunakan polygon/morph shapes hanya bila membantu affordance atau status.
- Referensi dengan GPL-3.0 (Rhythm, Orion Store) dan referensi bertema aset/brand pihak ketiga hanya untuk observasi tingkat tinggi; tidak boleh mengambil source, screenshot, art, ikon, copy, atau token set.

## Validasi desain pada C2/G2

1. Theme preview untuk light/dark, dynamic/fallback jika produk memilih dukungan, serta font scale normal/large.
2. Preview compact + expanded untuk drive/list-detail/player; uji resize/fold pada layout yang didukung.
3. Semantics tests untuk aksi/status/progress, TalkBack labels, fokus/keyboard, contrast dan state yang tidak bergantung pada warna.
4. Uji reduced motion dan animasi normal; memastikan semua informasi/tindakan tetap terbaca tanpa motion.
5. Pertahankan batas dependency serta API contract dari A/B; fake data tidak boleh menyamarkan state bisnis yang belum didefinisikan.

**Tidak ada UI atau dependency yang diubah oleh C3.** Ini adalah keputusan bahasa desain sementara untuk membimbing C2/G2; realisasi visual tetap menunggu kontrak bisnis dan implementasi bertahap.
