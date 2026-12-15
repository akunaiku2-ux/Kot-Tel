# Kontrak Agen B → Agen C (dan permintaan ke Agen A)

**Versi: 0.3.0 (draf)** · 2026-12-15 UTC · Pemilik: Agen B. Sumber kebenaran ganda: dokumen ini + tanda tangan Kotlin di paket `api` tiap modul B. Perubahan breaking wajib issue `contract-change` (U3).

## Prinsip

- Semua operasi berat `suspend` atau mengembaliki `Flow`; tidak ada `runBlocking`, tidak ada callback Android di API publik.
- Status `Flow` dingin/aman dikoleksi berulang; `StateFlow` untuk status agregat. Error bertipe (`sealed interface` / enum + pesan), bukan pengecualian tak terduga.
- Semua ID `String` stabil (UUID), semua ukuran `Long` byte, semua waktu `Long` epoch millis UTC (dapat disuntik via `Clock` untuk tes).
- Modul B tidak bergantung pada C. C boleh bergantung pada `:core:transfer`, `:core:stream`, `:core:cache`, `:core:fetch`, `:core:backup`, `:core:torrent`.
- Prefiks paket: `app.tgcloud.core.<modul>.api`.

## 1. `:core:transfer` — TransferController

```kotlin
interface TransferController {
    suspend fun enqueueUpload(request: UploadRequest): String          // job id
    suspend fun enqueueDownload(request: DownloadRequest): String
    suspend fun pause(jobId: String): Boolean
    suspend fun resume(jobId: String): Boolean
    suspend fun cancel(jobId: String): Boolean
    suspend fun setPriority(jobId: String, priority: JobPriority): Boolean
    fun observeJobs(): Flow<List<JobUi>>
    fun observeJob(jobId: String): Flow<JobUi?>
    fun engineState(): Flow<EngineState>
}

data class UploadRequest(
    val sourceUri: String, val displayName: String, val mimeType: String?,
    val destFolderId: String, val priority: JobPriority = JobPriority.NORMAL,
    val wifiOnly: Boolean = true, val encrypt: Boolean = true,
    val idempotencyKey: String? = null, // <=255 karakter; enqueue-or-return, payload berbeda ditolak
)
data class DownloadRequest(
    val fileId: String, val destUri: String?, val destFolderId: String?,
    val priority: JobPriority = JobPriority.NORMAL, val wifiOnly: Boolean = true,
)
data class JobUi(
    val id: String, val kind: JobKind, val state: JobState, val priority: JobPriority,
    val displayName: String, val progressBytes: Long, val totalBytes: Long,
    val partsDone: Int, val partsTotal: Int, val error: String?,
    val resumeAtMillis: Long?, val createdAtMillis: Long, val updatedAtMillis: Long,
    val remoteId: String? = null, // hanya diisi setelah TransferGateway.verify berhasil
)
enum class JobKind { UPLOAD, DOWNLOAD, FETCH, TORRENT, BACKUP, RESTORE }
enum class JobState {
    QUEUED, PREPARING, RUNNING, PAUSED, WAITING_COOLDOWN, WAITING_NETWORK,
    VERIFYING, COMPLETED, FAILED, CANCELLED,
}
enum class JobPriority { LOW, NORMAL, HIGH, USER_INITIATED }
data class EngineState(val running: Int, val queued: Int, val coolingUntilMillis: Long?, val wifiOnly: Boolean)
```

`WAITING_COOLDOWN` selalu menyertakan `resumeAtMillis` (hitung mundur FLOOD_WAIT dari pool A). `progressBytes` tidak pernah menurun kecuali job diulang dari awal (dicatat `attempts`).

## 2. `:core:transfer` — SystemRequirements

```kotlin
interface SystemRequirements {
    fun snapshot(): RequirementSnapshot
    fun allFilesAccessIntent(): Intent
    fun batteryOptimizationIntent(): Intent
    fun notificationSettingsIntent(): Intent
}
data class RequirementSnapshot(
    val notifications: Boolean, val allFilesAccess: Boolean,
    val legacyStorage: Boolean, val batteryOptimizationIgnored: Boolean,
    val foregroundServiceDeclared: Boolean, val canScheduleExactWork: Boolean,
    val missingKeys: List<String>,   // string resource keys untuk C
)
```
Kunci string yang disediakan modul: `tgcloud_perm_notifications_*`, `tgcloud_perm_all_files_*`, `tgcloud_perm_battery_*` (nama dapat ditimpa `:app`).

## 3. `:core:stream` — StreamSessionManager / PlaybackSource

```kotlin
interface StreamSessionManager {
    suspend fun open(file: PlayableFile): PlaybackSource
    suspend fun close(sessionId: String)
    fun observeSessions(): Flow<List<StreamSession>>
    fun externalPlayerIntent(source: PlaybackSource, chooserTitle: String): Intent
    fun mediaDataSourceFactory(): DataSource.Factory   // Media3, pemutar internal
}
data class PlayableFile(
    val fileId: String, val displayName: String, val mimeType: String,
    val sizeBytes: Long, val partSizes: List<Long>, val encrypted: Boolean,
)
data class PlaybackSource(
    val sessionId: String, val loopbackUrl: String, val mimeType: String,
    val sizeBytes: Long, val token: String, val expiresAtMillis: Long,
)
data class StreamSession(val id: String, val fileId: String, val clients: Int, val bytesSent: Long)
```
- `loopbackUrl` = `http://127.0.0.1:<port>/stream/<token>/<nama-berkas>`; tanpa token → 404. Mendukung `GET`, `HEAD`, `Range` (206/416), `Accept-Ranges`, `Content-Range`, `Content-Length`.
- Pemutar internal memakai `mediaDataSourceFactory()` yang membaca LANGSUNG dari lapisan stream (tanpa HTTP); pemutar eksternal memakai `externalPlayerIntent()`.
- Sesi kedaluwarsa saat `close()` atau tidak ada klien melewati batas idle; token selalu baru per sesi.

## 4. `:core:cache` — CacheController / CacheManager

```kotlin
interface CacheController {
    fun usage(): Flow<CacheUsage>
    suspend fun setLimit(maxBytes: Long)
    suspend fun clear(kind: CacheKind): Long      // bytes freed
    suspend fun thumbnail(fileId: String, mimeType: String, source: ByteArray?): ByteArray?
}
data class CacheUsage(val totalBytes: Long, val limitBytes: Long, val byKind: Map<CacheKind, Long>)
enum class CacheKind { STREAM, THUMBNAIL, FILE, TEMP, TDLIB }
interface CacheManager {  // dipakai :core:stream dan :core:transfer
    suspend fun open(key: String, kind: CacheKind): CacheHandle?
    suspend fun put(key: String, kind: CacheKind, bytes: ByteArray): CacheHandle
    suspend fun release(handle: CacheHandle)
    suspend fun enforceLimit()
}
```

## 5. `:core:fetch` — LinkFetchController

```kotlin
interface LinkFetchController {
    suspend fun enqueue(request: LinkRequest): String       // job id, satu antrian dengan transfer
    fun observeJobs(): Flow<List<JobUi>>                 // JobKind.FETCH
}
data class LinkRequest(
    val url: String, val headers: Map<String, String> = emptyMap(),
    val destFolderId: String, val displayName: String? = null,
    val wifiOnly: Boolean = true, val maxBytes: Long = 2L * 1024 * 1024 * 1024,
)
```
Nama berkas dari `Content-Disposition` bila ada; redirect diikuti terbatas; server tanpa `Accept-Ranges` memakai disk sementara berbatas yang dihapus otomatis.

## 6. `:core:backup` — BackupController

```kotlin
interface BackupController {
    fun observeRules(): Flow<List<BackupRule>>
    suspend fun upsertRule(rule: BackupRule): String
    suspend fun removeRule(ruleId: String): Boolean
    suspend fun runNow(ruleId: String): String          // job id
    fun observeHistory(): Flow<List<BackupRun>>
    suspend fun restore(runId: String, targetUri: String?): String
}
data class BackupRule(
    val id: String, val sourceUri: String, val destFolderId: String,
    val includeGlobs: List<String>, val excludeGlobs: List<String>,
    val wifiOnly: Boolean, val chargingOnly: Boolean, val periodicHours: Int,
    val keepVersions: Int, val folderLayout: FolderLayout, val enabled: Boolean,
)
enum class FolderLayout { SOURCE_TREE, DATE_YYYY_MM, BY_TYPE, USER_RULE }
data class BackupRun(val id: String, val ruleId: String, val startedAt: Long, val finishedAt: Long?,
    val added: Int, val changed: Int, val unchanged: Int, val deleted: Int, val bytes: Long, val error: String?)
```

## 7. `:core:torrent` — TorrentController

```kotlin
interface TorrentController {
    suspend fun addMagnet(uri: String, destFolderId: String): String
    suspend fun addTorrent(bytes: ByteArray, destFolderId: String): String
    suspend fun listFiles(torrentId: String): List<TorrentFile>
    suspend fun selectFiles(torrentId: String, fileIndexes: Set<Int>): Boolean
    fun observeTorrent(torrentId: String): Flow<TorrentState>
    suspend fun pause(torrentId: String): Boolean
    suspend fun remove(torrentId: String, deleteTemp: Boolean): Boolean
}
data class TorrentFile(val index: Int, val path: String, val sizeBytes: Long, val doneBytes: Long)
data class TorrentState(val id: String, val name: String, val progressBytes: Long, val totalBytes: Long,
    val downloadBytesPerSec: Long, val uploadBytesPerSec: Long, val state: String, val tempBytes: Long)
```
**Status jujur:** belum ada engine native; `addMagnet` mengembalikan state `UNSUPPORTED_ENGINE` sampai binding arm64 diverifikasi (DECISION_LOG #6).

## 8. Permintaan kontrak ke Agen A (`contract-request`)

| Kebutuhan | Usulan tanda tangan | Dipakai oleh |
|---|---|---|
| Unduh parsial | `suspend fun BotPool.downloadRange(part: PartRef, offset: Long, limit: Int): ByteArray` | stream, transfer |
| Sumber part on-demand | `interface PartSource { fun open(idx: Int, offset: Long, limit: Int): Flow<ByteArray> }` | transfer |
| Pemetaan range | `fun rangeToParts(manifest: FileManifest, start: Long, end: Long): List<PartSlice>` | stream |
| Idempotensi | `suspend fun UploadLedger.has(partKey: String): Boolean` + `fun partKey(fileId, idx, sha256)` | transfer |
| Cooling | `data class Cooldown(val resumeAtMillis: Long, val scope: String)` dari `BotPool.status` | transfer |
| Pembersihan cache TDLib | `suspend fun TgClient.optimizeStorage(maxBytes: Long): Long` | cache |
| Waktu tersuntik | `interface TimeSource { fun nowMillis(): Long }` di `:core:common` | semua |

**Pembaruan koordinasi 2026-12-15:** draf Agen A pada PR #9 yang ditinjau B di HEAD `915ef6e` (PR kini maju ke `6bf81b7`, CI `49528575259` lulus, belum merge/tagged) mencakup seluruh kebutuhan issue #7 melalui `TelegramClient.readPartRange`, `ChunkReader.readPlaintext`, `RandomAccessByteSource`, `ChunkManifest`/`ChunkLayout` dengan ukuran plaintext/stored terpisah, `UploadPartLedger`, `AccountCooldownStore.resumeAt`, `TelegramClient.optimizeStorage`, dan `TimeSource`. Ini API usulan, bukan dependency yang tersedia di `main`; B tidak meminta breaking change dari draf tersebut dan akan menambahkan adaptor setelah `contract-v0` masuk.

Sambil menunggu: adaptor tipis + fake di `internal/fake`, tidak berhenti (U3).
