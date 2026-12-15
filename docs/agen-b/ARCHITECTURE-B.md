# Arsitektur wilayah B

2026-12-15 UTC. Kotlin murni, minSdk 26, arm64-v8a, serverless.

## Peta modul

```
:core:transfer  ──(ports/fake)──> kontrak A (belum v0)
      ▲                 │
      │                 ├──> :core:cache (CacheManager)
      │                 ▼
:core:fetch  :core:backup  :core:torrent   :core:stream ──> :core:cache
                                               │
                                               └──> Ktor CIO loopback + Media3 DataSource
```
Arah: B → A (nanti), B → B, C → A/B. Tidak ada B → C, tidak ada A → B.

## Sumber kebenaran status

`transfer.db` (Room milik B) adalah satu-satunya status持久; state engine di memori hanya cache turunan. Setiap transisi status ditulis ke Room SEBELUM `Flow` dipancarkan. Saat proses mati, `TransferEngine` dibangun ulang dari `jobs`/`job_parts`: part `DONE` tidak dikirim ulang, `RUNNING` di-reset ke `QUEUED`, `attempts` bertambah. Idempotensi: sebelum mengirim ulang, tanya ledger (fake A saat ini).

## Model state job

```
QUEUED ──> PREPARING ──> RUNNING ──> VERIFYING ──> COMPLETED
  │            │            │  │         │
  │            │            │  ├──> WAITING_COOLDOWN ──> QUEUED (setelah resumeAt)
  │            │            │  ├──> WAITING_NETWORK ───> QUEUED (Wi-Fi kembali)
  │            │            │  └──> FAILED (retry terbatas)
  │            │            ├──> PAUSED ──> QUEUED
  │            │            └──> CANCELLED
  └────────────┴───────────────> CANCELLED
```
Transisi ilegal ditolak `JobStateMachine` (murni, teruji fuzz urutan). State terminal: `COMPLETED`, `FAILED`, `CANCELLED`.

## Antrian

`TransferScheduler` murni: input kandidat + `EngineConfig` (batas global, per jenis, Wi-Fi, cooling, prioritas). Urutan: `USER_INITIATED > HIGH > NORMAL > LOW`, lalu `createdAt` (FIFO), lalu `id` untuk determinisme. Job `WAITING_COOLDOWN` dengan `resumeAt > now` tidak eligible. Tidak ada busy-wait: engine tidur sampai event (job baru / jaringan / timer cooling) dan memakai `Dispatchers.IO.limitedParallelism(4)`.

## Pemetaan Range → part/chunk

`PartRangeMapper` murni: untuk `partSizes = [p0, p1, …]` dan `[start, end]` inklusif, hasil `List<PartSlice(partIndex, partOffset, length, fileOffset)>` berurutan, tanpa celah/tumpang, `sum(length) == end-start+1`. Kompleksitas O(log n) dengan prefix sum + binary search. `RangeSpec.parse` mengikuti RFC 9110: `bytes=a-b`, `bytes=a-`, `bytes=-n`, clamp `b` ke `size-1`, 416 bila `a >= size` atau `a > b`. HEAD memakai parser yang sama. Enkripsi per chunk: slice diperluas ke batas chunk (A's `ChunkCodec`) lalu dipangkas; `cipherStride` dimasukkan sebagai parameter murni agar teruji.

## Prefetch adaptif

`PrefetchPlanner`: lookahead = `clamp(2 × rata-rata laju baca × 2 detik, 256 KiB, 4 MiB)`; maksimal 2 permintaan paralel per sesi; seek jauh (> lookahead) membatalkan prefetch lama; semua permintaan lewat `PartRangeSource` dengan prioritas `LOW` agar tidak memicu flood di pool A. Cache LRU bersama `:core:cache` (`CacheManager`), eviksi tidak pernah menghapus handle yang sedang dipegang pembaca.

## TransferService & ketahanan

FGS `dataSync` hanya dari aksi pengguna; `onTimeout(int,int)` → checkpoint + `stopSelf()` + `TransferResumeWorker` (WorkManager). Checkpoint tiap ≤5 detik / tiap part. Notifikasi progres dengan aksi jeda/lanjut/batal. BOOT_COMPLETED hanya menjadwalkan worker, tidak memulai FGS.

## Buffer & backpressure

Tidak ada `ByteArray` seukuran berkas. Unit kerja = part/chunk ≤ 512 KiB. Pipeline `Flow<ByteArray>` dengan buffer kecil, `limitedParallelism`, `ensureActive()` di tiap iterasi, dan `CancellationException` diteruskan. Unduh menulis langsung ke `FileChannel.position(offset)` atau SAF `ParcelFileDescriptor` (tanpa berkas gabungan sementara).

## Pengujian

Algoritma murni diuji dua jalur: (1) JUnit di `src/test` tiap modul (CI, setelah C menambahkan tugas modul), (2) harness Kotlin JVM `tests/integration/agen-b/AlgorithmChecks.kt` yang benar-benar dikompilasi & dijalankan di sandbox. Tes engine memakai fake `TransferGateway` dengan clock virtual dan "crash" = cancel scope di tengah + bangun ulang dari Room in-memory.
