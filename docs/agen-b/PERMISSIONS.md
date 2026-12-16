# Izin & persyaratan sistem wilayah B

Deklarasi ada di `core/transfer/src/main/AndroidManifest.xml`, `core/stream/src/main/AndroidManifest.xml`, dan `core/torrent/src/main/AndroidManifest.xml` (manifest modul digabung otomatis ke `:app`). Backup memakai SAF + WorkManager dan tidak meminta izin media tambahan. Prinsip: seminimal mungkin, aplikasi sideload tidak membutuhkan izin Play-only kecuali fungsional.

| Izin | Modul | Alasan | Konsekuensi bila ditolak |
|---|---|---|---|
| `INTERNET` | semua | Telegram & HTTP | transfer/stream gagal total |
| `ACCESS_NETWORK_STATE` | transfer, stream, fetch, backup | batas Wi-Fi / hemat data | kebijakan Wi-Fi tidak bisa ditegakkan; fallback aman = izinkan |
| `POST_NOTIFICATIONS` (SDK 33+) | transfer, torrent | progres FGS | FGS tetap jalan, notifikasi tidak terlihat; C harus menjelaskan |
| `FOREGROUND_SERVICE` | transfer, torrent | FGS Android 14+ | tidak bisa menjalankan layanan latar |
| `FOREGROUND_SERVICE_DATA_SYNC` | transfer, torrent | tipe `dataSync` | `SecurityException` saat `startForeground` di SDK 34+ |
| `WAKE_LOCK` | WorkManager | izin transitif dari library WorkManager; modul tidak meminta manual wake lock | WorkManager mengelola wake lock untuk worker aktif |
| `RECEIVE_BOOT_COMPLETED` | WorkManager | receiver internal WorkManager memulihkan pekerjaan terjadwal | pekerjaan persisten yang tersimpan di WorkManager dipulihkan; tidak ada receiver FGS buatan B |
| Exact alarm access (SDK 31+, tidak diminta) | transfer | `canScheduleExactWork` melaporkan status sistem; B menjadwalkan lewat WorkManager inexact | jadwal bisa tertunda oleh sistem, durable queue tetap diproses oleh WorkManager |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | transfer | deep link ke pengaturan | Doze dapat menunda transfer panjang; WorkManager jadi pelanjut |
| `MANAGE_EXTERNAL_STORAGE` (SDK 30+) | transfer | restore ke path bebas / semua berkas | fallback: SAF `ACTION_OPEN_DOCUMENT_TREE` atau MediaStore |
| `READ/WRITE_EXTERNAL_STORAGE` (`maxSdkVersion=28`/`32`) | transfer | SDK lama | tidak berlaku di SDK baru |

## API untuk C

`SystemRequirements.snapshot()` adalah query satu kali; UI sebaiknya memanggil ulang saat kembali dari Settings/onResume. Snapshot mengembalikan status boolean + `missingKeys` berisi kunci string resource untuk ditampilkan UI: `tgcloud_perm_notifications_consequence`, `tgcloud_perm_all_files_consequence`, `tgcloud_perm_battery_consequence`, dan `tgcloud_perm_exact_work_consequence`. Kunci exact-work bersifat informasional (WorkManager memakai jadwal inexact); tidak ada exact-alarm intent atau izin yang diminta. `allFilesAccessIntent()` memakai `Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION` + `Uri.fromParts("package", …)`; `batteryOptimizationIntent()` memakai `Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` dengan fallback `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`. [TERVERIFIKASI-KODE] pola ini di `Mahmud0808/TeleDrive` `core/permissions/AllFilesAccess.kt:9-20` dan `BatteryOptimization.kt:9-19`.

## Verifikasi platform

- [DARI-DOKUMENTASI] Android 14: wajib `android:foregroundServiceType` + izin bertipe (`developer.android.com/develop/background-work/services/fgs/service-types`).
- [DARI-DOKUMENTASI] Android 15: `dataSync` maksimal 6 jam/24 jam, `Service.onTimeout(int,int)`, larangan FGS dari BOOT_COMPLETED (`.../fgs/timeout`, `.../behavior-changes-15`).
- [DARI-DOKUMENTASI] Android 16: job yang dimulai dari FGS tunduk kuota (`.../fgs/changes`).
