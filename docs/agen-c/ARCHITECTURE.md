# Arsitektur aplikasi — Agen C

Status snapshot: 2026-12-15. Dokumen ini menjelaskan implementasi C pada branch sesi; bukan klaim integrasi produksi dengan Telegram atau service Agen A/B.

## Komposisi aplikasi

- **`TgCloudApplication`** adalah Hilt composition root dan mendaftarkan `HiltWorkerFactory` melalui `WorkManager Configuration.Provider`. StrictMode hanya diaktifkan pada proses debug.
- **`MainActivity`** adalah satu Activity yang memasang konten Compose melalui `TgCloudApp`.
- **`TgCloudApp`** membaca state pengaturan dengan `collectAsStateWithLifecycle`, menampilkan loading/error settings, dan membungkus konten dengan `TgCloudTheme`.
- **Navigation Compose** memakai typed/serializable routes. Onboarding menjadi start destination bila belum selesai; setelah selesai, Drive dibuka. Navigasi top-level memakai bottom bar pada layar compact dan rail mulai lebar 840 dp.
- Top-level destinations: Drive, Transfers, Channels, Accounts, Settings. File Detail dan Player menjadi route turunan Drive; Cache, Backup, Torrent, dan Sync dibuka dari Settings.

## Batas modul

- **`:app`** menghubungkan Activity, navigasi, Hilt, DataStore settings, dan implementasi repository lokal.
- **`:core:designsystem`** berisi tema, tokens, komponen state/progress, dan semantics UI tests yang dipakai fitur.
- **`:feature:*`** memiliki screen dan state per fitur; ViewModel menggunakan alur state satu arah/`StateFlow`, dan UI mengumpulkan state lifecycle-aware. Repository interfaces menjadi seam data agar screen tidak terikat ke backend.
- **`:core:*`** dikelola sesuai batas Agen A/B/C. Dependency direction diperiksa oleh `scripts/verify-deps.sh`; A tidak boleh bergantung pada B/C, B tidak boleh bergantung pada C. App tidak menghubungkan service produksi A/B hanya karena modul kontrak sudah tersedia.

## Data path saat ini

`LocalDemoRepositoryModule` di app mengikat interface fitur ke local demo implementations. Drive memakai `EmptyDriveRepository`; akun, File Detail, Player, Channels, Transfers, Cache, Backup, Torrent, dan Sync menggunakan adapter demo lokal.

DataStore hanya dipakai untuk preferensi tema/dynamic color dan status onboarding. API ID/hash pada onboarding hanya draft di ViewModel, dibersihkan sebelum meninggalkan alur, dan tidak ditulis ke DataStore atau dikirim ke Telegram.

UI lokal ini bukan service yang berfungsi:

- C tidak melakukan auth, upload/download, indexing, atau request ke Telegram.
- Backup/Torrent/Sync adalah preview inert; tidak membaca/menulis file atau index, mem-parsing link, maupun memulai download.
- Pause/resume/prioritize/cancel pada Transfers tetap disabled sampai kontrak dan service B tersedia.
- Action callback yang belum memiliki service tidak boleh dihubungkan atau dipresentasikan sebagai operasi sukses.

G3/G4 menunggu review kontrak A/B dan service APIs. Mapping kebutuhan sebelum integrasi tercatat pada [UI-NEEDS.md](UI-NEEDS.md).

## State dan verifikasi

Fitur menggunakan state eksplisit untuk loading, empty/content, error/retry, serta callback yang relevan; Compose screen dan ViewModel diuji dengan local fakes. PR CI menjalankan debug assemble, test tasks app/design system/features/core yang dikonfigurasi, `ktlintCheck`, Detekt, serta `:app:lintDebug`; sesudahnya CI memeriksa ABI/zip alignment dan mengunggah APK debug.

Run CI PR #13 `49708384330` attempt 2 pada head `defb123` lulus full Debug verification, Bash serta PowerShell release-preflight, dan upload APK. Job release dilewati karena run terjadi pada PR; lihat [STATUS.md](STATUS.md) dan [CI-OPTIMIZATION.md](CI-OPTIMIZATION.md) untuk rincian dan keterbatasan Agen A.

## Release dan performa

Aplikasi menargetkan `arm64-v8a`, `minSdk 26`, `targetSdk 37`, dan compile SDK Android 37 minor API 1. Release menggunakan R8 optimized resource shrinking. Workflow menandatangani release hanya bila semua signing secrets tersedia; tanpa secrets artifact diberi label unsigned.

`:benchmark` saat ini masih placeholder—belum ada Macrobenchmark/Baseline Profile yang aktif. Belum ada bukti install/launch perangkat, soak test, atau profiling konsumsi resource. Lihat [BUILD.md](../BUILD.md) dan [LIMITATIONS.md](LIMITATIONS.md).
