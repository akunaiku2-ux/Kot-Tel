# Catatan lisensi Agen C

Tanggal audit awal: 2026-12-15 UTC. Referensi C3 hanya dipakai untuk observasi desain; tidak ada kode, screenshot, font, ikon, logo, teks produk, atau aset pihak ketiga yang disalin ke aplikasi.

## Proyek dan referensi

- Repository ini memiliki `LICENSE` Apache-2.0. Semua kode Agen C ditulis baru.
- `android/compose-samples`, commit `924e1b5587f54f1a8b48c39aee0f30c2f503f97d`, Apache-2.0; C3 meninjau README, visual dan pola layout/theme.
- `android/nowinandroid`, commit `2982e63cb691ad49cd009aab43dc206fee6699c2`, Apache-2.0; ditinjau sebelumnya sebagai referensi convention plugins. Tidak ada kode/aset disalin.
- `devrath/Material-3-Design-Kit`, commit `4d26a5a84cb594b6f3150e2220e3d0a60c904251`, Apache-2.0; snapshot terakhir diperbarui 2023-10-19. Contoh dan GIF tidak disalin; materi dianggap pra-Expressive/stale.
- `storytold/craft-launcher`, commit `4d971971cc66cfe671353dbd6e763b97dd56f79f`, Apache-2.0 (dual MIT/Apache repo). Hanya baca README/mockups dan struktur; README sendiri menyatakan mockup belum sama dengan build. ArtCraft wordmark/logo dan brand asset memiliki batas lisensi terpisah; tidak dipakai.
- `cromaguy/Rhythm`, commit `a5d230d5fe7dfb4b056a8158357bed826f0a84ea`, GPL-3.0. Hanya observasi theme/layout dan screenshot player. Tidak menyalin code, screenshot, cover album, foto artis, font atau ikon.
- `RookieEnough/Orion-Store`, commit `0960edc3e267c3da1d75381e6c2a1252631d7dc1`, GPL-3.0. Hanya observasi theme README/code dan pola opsi user; tidak menyalin code, theme, SVG, ikon atau screenshot.
- Sumber resmi Material 3/Android Developer dan halaman ArtCraft ditautkan dalam `design/COVERAGE.md`; tidak ada berkas/konten yang di-vendor.

## Dependensi langsung / build tools (snapshot katalog)

| Komponen | Koordinat / versi | Lisensi (status awal) |
|---|---|---|
| Android Gradle Plugin | `com.android.tools.build:gradle:9.5.3` | Apache-2.0 (Google Android build tools) |
| Kotlin Compose compiler plugin | `org.jetbrains.kotlin:compose-compiler-gradle-plugin:2.4.10` | Apache-2.0 |
| Jetpack Compose BOM | `androidx.compose:compose-bom:2026.12.00` | AndroidX, Apache-2.0 |
| Activity Compose | `androidx.activity:activity-compose:1.13.0` | AndroidX, Apache-2.0 |
| ktlint rules wrapper | `dev.detekt:detekt-rules-ktlint-wrapper:2.0.0-alpha.8` | Apache-2.0 (bundled with detekt line; confirm in final license report) |
| detekt | `dev.detekt:detekt-gradle-plugin:2.0.0-alpha.8` (plugin id `dev.detekt`) | Apache-2.0 |
| Dagger Hilt | `com.google.dagger:hilt-android:2.61` + Gradle plugin | Apache-2.0 |
| KSP | `com.google.devtools.ksp:symbol-processing-gradle-plugin:2.3.15` | Apache-2.0 |
| Gradle wrapper | Gradle 9.9.4 | Apache-2.0 |

AGP 9 built-in Kotlin aktif; plugin `org.jetbrains.kotlin.android` klasik tidak diterapkan. Katalog saat audit mendeklarasikan compiler plugin Compose/Kotlin 2.4.10. Lihat [`TOOLCHAIN.md`](TOOLCHAIN.md) untuk alasan kompatibilitas dan bukti CI.

Ini inventaris langsung awal, **bukan** laporan lisensi transitive ter-resolve. Tanpa Java/SDK lokal, Gradle license-report tidak dapat dijalankan; C7.7 perlu membangun inventaris resolved penuh serta vulnerability audit sebelum rilis.
