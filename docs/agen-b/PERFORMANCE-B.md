# Kinerja wilayah B — metode & hasil yang benar-benar terukur

2026-12-15 UTC. Angka hanya dari pengukuran nyata dengan metode dicatat. **Belum ada angka perangkat/APK**; hasil di bawah berasal dari toolchain dan algoritma JVM sandbox.

## Yang TERUKUR

| Pengukuran | Metode | Hasil |
|---|---|---|
| Toolchain | JDK jdk4py 21.0.13.1 + Kotlin compiler 2.4.10 | smoke test `kotlin-jvm-smoke-ok` |
| Algoritma murni | Kompilasi keenam `*/algorithm/*.kt` + `tests/integration/agen-b/AlgorithmChecks.kt`; eksekusi jar JVM | `AGENT-B-ALGORITHM-CHECKS-PASS: transfer, range, cache, backup, fetch, torrent; exhaustive small part ranges` |
| ktlint | ktlint 2.0.0 terhadap keenam module `src/**/*.kt` dan `tests/integration/agen-b/AlgorithmChecks.kt` | exit 0; `.editorconfig` invalid style value warns and defaults to KTLINT_OFFICIAL |

Perintah JVM terakhir (toolchain sementara):

```bash
FILES=$(find core/{transfer,stream,torrent,fetch,backup,cache}/src/main/kotlin -path '*/algorithm/*.kt' -type f)
kotlinc $FILES tests/integration/agen-b/AlgorithmChecks.kt \
  -classpath /tmp/tgtools/package/lib/kotlin-stdlib.jar -include-runtime -d /tmp/agen-b-checks.jar
java -jar /tmp/agen-b-checks.jar
```

## Yang BELUM terukur (butuh Android build/perangkat)

- Compile/unit/instrumentation enam modul B, APK debug/release, fake gateway end-to-end, dan Telegram nyata.
- Throughput, RAM/CPU/baterai, `dumpsys batterystats`, wakeup/wakelock, ukuran dependensi/APK dan `.so` libtorrent.
- Uji ketahanan 24 jam, LeakCanary, seek/resume Media3 internal/eksternal.

## Anggaran (target U8, BUKAN hasil)

APK arm64 < 45–60 MB; RAM idle < 200 MB; upload/stream < 400 MB; CPU idle ~0%; cold start < 2 s. Ini target, bukan pengukuran.

## Desain

Buffer ≤ 512 KiB per part, Flow ber-backpressure, prefetch dibatasi 4 MiB & dua permintaan paralel, eviksi LRU tidak menyentuh handle aktif. RunBlocking hanya dipakai pada adapter Media3 dan dijaga agar tidak jalan di main thread; perlu uji perangkat sebelum mengklaim performa.
