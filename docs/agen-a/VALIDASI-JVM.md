# Validasi JVM mandiri Agen A

Dijalankan 2026-12-15 UTC pada branch Agen A. Ini **bukan** Gradle Android, Robolectric, KSP, Room, lint, CI, atau tes perangkat. Tidak memvalidasi implementasi SQLite/Room. Sandbox tidak memiliki Android SDK/JDK secara bawaan; artefak di bawah ditempatkan di `/tmp` dan tidak disimpan di Git.

## Toolchain dan hasil

- JDK: `jdk4py==17.0.9.2` dari PyPI (Temurin 17.0.9).
- Kompiler: paket npm `kotlin-compiler@2.4.10`, sama dengan Kotlin version catalog proyek.
- JUnit 4.13.2 dan Hamcrest 3.0: JAR di dalam paket npm `@vscjava/java-language-server@0.1.2`.
- Kompilasi strict (`-Xexplicit-api=strict -jvm-target 17`) lulus untuk modul JVM `model`, `common`, `telegram`, `botpool`, `chunk`, `security`, `index`, `sync`, `testing`, dan **hanya interface** `database/Repositories.kt`. Setiap modul dikompilasi ke JAR terpisah sesuai urutan dependensi.
- JUnitCore: 14 tes `core:testing` lulus (termasuk tiga tes persaingan claim dan rekonsiliasi fake) dan 16 tes `core:chunk` (mapper, planner, SHA-256, borrowed slice) lulus. Ada warning nama parameter `Continuation.resumeWith` pada helper test `SuspendTest.kt`; bukan kegagalan. Tes threaded fake bukan bukti keamanan database persisten atau multi-proses.

## Reproduksi

Perlu akses ke PyPI dan npm. Jalankan dari root repo; tidak mengubah file milik C atau hasil proyek.

```bash
set -e
mkdir -p /tmp/kot-a-tools/kotlin /tmp/kot-a-tools/junit /tmp/kot-a-tools/modules
python3 -m pip download --no-deps --only-binary=:all: 'jdk4py==17.0.9.2' -d /tmp/kot-a-tools
python3 -m pip install --no-deps --target /tmp/kot-a-tools/jdk /tmp/kot-a-tools/jdk4py-17.0.9.2-*.whl
npm pack kotlin-compiler@2.4.10 --pack-destination /tmp/kot-a-tools --silent
npm pack @vscjava/java-language-server@0.1.2 --pack-destination /tmp/kot-a-tools --silent
tar -xzf /tmp/kot-a-tools/kotlin-compiler-2.4.10.tgz -C /tmp/kot-a-tools/kotlin
tar -xzf /tmp/kot-a-tools/vscjava-java-language-server-0.1.2.tgz -C /tmp/kot-a-tools/junit \
  package/server/plugins/org.junit_4.13.2.v20240929-1000.jar package/server/plugins/org.hamcrest_3.0.0.jar
export JAVA_HOME=/tmp/kot-a-tools/jdk/jdk4py/java-runtime
export PATH="$JAVA_HOME/bin:$PATH"
K=/tmp/kot-a-tools/kotlin/package/bin/kotlinc
dir=/tmp/kot-a-tools/modules
JUNIT=/tmp/kot-a-tools/junit/package/server/plugins/org.junit_4.13.2.v20240929-1000.jar
HAM=/tmp/kot-a-tools/junit/package/server/plugins/org.hamcrest_3.0.0.jar
cp=""
for module in model common telegram botpool chunk database security index sync testing; do
  if [ "$module" = database ]; then
    files=(core/database/src/main/kotlin/app/tgcloud/core/database/Repositories.kt)
  else
    mapfile -t files < <(find "core/$module/src/main/kotlin" -name '*.kt' | sort)
  fi
  if [ -n "$cp" ]; then
    "$K" -Xexplicit-api=strict -jvm-target 17 -classpath "$cp" "${files[@]}" -d "$dir/$module.jar"
  else
    "$K" -Xexplicit-api=strict -jvm-target 17 "${files[@]}" -d "$dir/$module.jar"
  fi
  cp="${cp:+$cp:}$dir/$module.jar"
done
mapfile -t tests < <(find core/testing/src/test/kotlin -name '*.kt' | sort)
"$K" -jvm-target 17 -classpath "$cp:$JUNIT:$HAM" "${tests[@]}" -include-runtime -d "$dir/testing-tests.jar"
java -cp "$dir/testing-tests.jar:$cp:$JUNIT:$HAM" org.junit.runner.JUnitCore \
  app.tgcloud.core.testing.DriveIndexStoreTest app.tgcloud.core.testing.FakeBotPoolTest \
  app.tgcloud.core.testing.FakeChunkServicesTest app.tgcloud.core.testing.FakeTelegramClientTest \
  app.tgcloud.core.testing.FakeTimeSourceTest app.tgcloud.core.testing.UploadPartLedgerTest \
  app.tgcloud.core.testing.UploadPartLedgerConcurrencyTest
"$K" -jvm-target 17 -classpath "$cp:$JUNIT:$HAM" \
  core/chunk/src/test/kotlin/app/tgcloud/core/chunk/PlaintextSha256Test.kt \
  core/chunk/src/test/kotlin/app/tgcloud/core/chunk/PartPlanTest.kt \
  core/chunk/src/test/kotlin/app/tgcloud/core/chunk/PlaintextRangeMappingTest.kt \
  core/chunk/src/test/kotlin/app/tgcloud/core/chunk/BorrowedByteSliceTest.kt \
  -include-runtime -d "$dir/chunk-tests.jar"
java -cp "$dir/chunk-tests.jar:$cp:$JUNIT:$HAM" org.junit.runner.JUnitCore \
  app.tgcloud.core.chunk.PlaintextSha256Test app.tgcloud.core.chunk.PartPlanTest \
  app.tgcloud.core.chunk.PlaintextRangeMappingTest app.tgcloud.core.chunk.BorrowedByteSliceTest
```

Hasil harus diperbarui saat source atau dependencies berubah. Verifikasi Android/Room tetap menggunakan CI yang mencakup task relevan, serta device/emulator bila diperlukan.
