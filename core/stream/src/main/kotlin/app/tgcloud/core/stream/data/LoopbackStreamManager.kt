package app.tgcloud.core.stream.data

import android.content.Intent
import android.net.Uri
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import app.tgcloud.core.stream.algorithm.RangeResult
import app.tgcloud.core.stream.algorithm.RangeSpec
import app.tgcloud.core.stream.api.PartRangeSource
import app.tgcloud.core.stream.api.PlayableFile
import app.tgcloud.core.stream.api.PlaybackSource
import app.tgcloud.core.stream.api.StreamSession
import app.tgcloud.core.stream.api.StreamSessionManager
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondOutputStream
import io.ktor.server.routing.get
import io.ktor.server.routing.head
import io.ktor.server.routing.routing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.IOException
import java.net.ServerSocket
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
public class LoopbackStreamManager
    @Inject
    constructor(
        private val source: PartRangeSource,
    ) : StreamSessionManager {
        private val sessions = ConcurrentHashMap<String, Session>()
        private val state = MutableStateFlow<List<StreamSession>>(emptyList())
        private val clientPermits = Semaphore(MAX_CONCURRENT_CLIENTS)

        @Volatile private var server: io.ktor.server.engine.EmbeddedServer<*, *>? = null

        @Volatile private var boundPort: Int? = null

        override suspend fun open(file: PlayableFile): PlaybackSource {
            require(file.fileId.isNotBlank() && file.sizeBytes >= 0L && file.mimeType.isNotBlank())
            startServer()
            val now = System.currentTimeMillis()
            val session =
                synchronized(this) {
                    sessions.entries.removeIf { (_, current) ->
                        if (current.expiresAtMillis <= now && current.clients.get() == 0) {
                            current.closed.set(true)
                            true
                        } else {
                            false
                        }
                    }
                    check(sessions.size < MAX_SESSIONS) { "Too many active stream sessions" }
                    val sessionId = UUID.randomUUID().toString()
                    val token = newToken()
                    Session(
                        sessionId,
                        token,
                        file,
                        now + SESSION_TTL_MS,
                        AtomicLong(0L),
                        AtomicInteger(0),
                        AtomicBoolean(false),
                    ).also { sessions[token] = it }
                }
            publish()
            val safeName = Uri.encode(file.displayName.ifBlank { "media" })
            return PlaybackSource(
                session.id,
                "http://127.0.0.1:$boundPort/stream/${session.token}/$safeName",
                file.mimeType,
                file.sizeBytes,
                session.token,
                session.expiresAtMillis,
            )
        }

        override suspend fun close(sessionId: String) {
            val entry = sessions.entries.firstOrNull { it.value.id == sessionId } ?: return
            entry.value.closed.set(true)
            sessions.remove(entry.key, entry.value)
            publish()
        }

        override fun observeSessions(): Flow<List<StreamSession>> = state.asStateFlow()

        override fun externalPlayerIntent(
            source: PlaybackSource,
            chooserTitle: String,
        ): Intent =
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(Uri.parse(source.loopbackUrl), source.mimeType)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                .let { Intent.createChooser(it, chooserTitle) }

        @UnstableApi
        override fun mediaDataSourceFactory(): DataSource.Factory =
            DataSource.Factory {
                DirectMediaDataSource(
                    source,
                    resolveFileId = { uri -> resolveFileId(uri) },
                    isSessionActive = { uri -> isSessionActive(uri) },
                )
            }

        private fun sessionFor(uri: Uri): Session? {
            val segments = uri.pathSegments
            val streamIndex = segments.indexOf("stream")
            val token = segments.getOrNull(streamIndex + 1)
            return token?.let(sessions::get)
        }

        private fun resolveFileId(uri: Uri): String =
            sessionFor(uri)?.takeIf { isSessionActive(uri) }?.file?.fileId
                ?: throw IOException("Unknown stream session")

        private fun isSessionActive(uri: Uri): Boolean =
            sessionFor(uri)?.let { session ->
                !session.closed.get() && System.currentTimeMillis() < session.expiresAtMillis
            } == true

        private suspend fun startServer() {
            if (server != null) return
            synchronized(this) {
                if (server != null) return
                val port = ServerSocket(0).use { it.localPort }
                val instance =
                    embeddedServer(CIO, host = LOOPBACK, port = port) {
                        routing {
                            get("/stream/{token}/{name...}") { serve(call = this.call, method = HttpMethod.Get) }
                            head("/stream/{token}/{name...}") { serve(call = this.call, method = HttpMethod.Head) }
                        }
                    }
                instance.start(wait = false)
                boundPort = port
                server = instance
            }
        }

        private suspend fun serve(
            call: io.ktor.server.application.ApplicationCall,
            method: HttpMethod,
        ) {
            val token = call.parameters["token"] ?: return call.respond(HttpStatusCode.NotFound)
            val session = sessions[token] ?: return call.respond(HttpStatusCode.NotFound)
            if (!constantTimeEquals(token, session.token)) return call.respond(HttpStatusCode.NotFound)
            if (session.closed.get() || System.currentTimeMillis() >= session.expiresAtMillis) {
                session.closed.set(true)
                sessions.remove(token, session)
                publish()
                return call.respond(HttpStatusCode.NotFound)
            }
            val size = session.file.sizeBytes
            val requested = RangeSpec.parse(call.request.headers[HttpHeaders.Range], size)
            if (requested is RangeResult.Unsatisfiable) {
                call.response.header(HttpHeaders.ContentRange, "bytes */$size")
                return call.respond(HttpStatusCode.RequestedRangeNotSatisfiable)
            }
            val range = requested as? RangeResult.Valid
            val start = range?.start ?: 0L
            val end = range?.endInclusive ?: (size - 1L)
            val length = if (size == 0L) 0L else end - start + 1L
            val status = if (range == null) HttpStatusCode.OK else HttpStatusCode.PartialContent
            call.response.header(HttpHeaders.AcceptRanges, "bytes")
            call.response.header(HttpHeaders.ContentLength, length.toString())
            if (range != null) call.response.header(HttpHeaders.ContentRange, "bytes $start-$end/$size")
            session.clients.incrementAndGet()
            try {
                if (method == HttpMethod.Head || length == 0L) {
                    call.respondOutputStream(ContentType.parse(session.file.mimeType), status, length) { }
                } else {
                    clientPermits.withPermit {
                        call.respondOutputStream(ContentType.parse(session.file.mimeType), status, length) {
                            var position = start
                            while (position <= end) {
                                if (session.closed.get() || System.currentTimeMillis() >= session.expiresAtMillis) {
                                    session.closed.set(true)
                                    throw IOException("Stream session closed")
                                }
                                val amount = minOf(READ_CHUNK.toLong(), end - position + 1L).toInt()
                                val bytes = source.readAt(session.file.fileId, position, amount)
                                if (bytes.isEmpty()) break
                                val written = minOf(bytes.size, amount)
                                write(bytes, 0, written)
                                position += written
                                session.bytesSent.addAndGet(written.toLong())
                            }
                            flush()
                        }
                    }
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                // Players routinely disconnect an old range after seeking.
            } finally {
                session.clients.decrementAndGet()
                publish()
            }
        }

        private fun publish() {
            state.update {
                sessions.values.map { session ->
                    StreamSession(session.id, session.file.fileId, session.clients.get(), session.bytesSent.get())
                }
            }
        }

        private fun newToken(): String =
            ByteArray(32).also(SecureRandom()::nextBytes).let {
                Base64.getUrlEncoder().withoutPadding().encodeToString(it)
            }

        private fun constantTimeEquals(
            left: String,
            right: String,
        ): Boolean = MessageDigest.isEqual(left.toByteArray(), right.toByteArray())

        private data class Session(
            val id: String,
            val token: String,
            val file: PlayableFile,
            val expiresAtMillis: Long,
            val bytesSent: AtomicLong,
            val clients: AtomicInteger,
            val closed: AtomicBoolean,
        )

        private companion object {
            const val LOOPBACK = "127.0.0.1"
            const val READ_CHUNK = 256 * 1024
            const val MAX_CONCURRENT_CLIENTS = 4
            const val MAX_SESSIONS = 32
            const val SESSION_TTL_MS = 30L * 60L * 1000L
        }
    }

@UnstableApi
private class DirectMediaDataSource(
    private val source: PartRangeSource,
    private val resolveFileId: (Uri) -> String,
    private val isSessionActive: (Uri) -> Boolean,
) : BaseDataSource(true) {
    private var uri: Uri? = null
    private var fileId: String = ""
    private var position: Long = 0L
    private var remaining: Long = C.LENGTH_UNSET.toLong()
    private var opened: Boolean = false

    override fun open(dataSpec: DataSpec): Long {
        transferInitializing(dataSpec)
        uri = dataSpec.uri
        check(Looper.myLooper() != Looper.getMainLooper()) { "Media3 DataSource must run off the main thread" }
        if (!isSessionActive(dataSpec.uri)) throw IOException("Stream session is closed")
        fileId = resolveFileId(dataSpec.uri)
        position = dataSpec.position
        val total = runBlocking(Dispatchers.IO) { source.size(fileId) }
        if (position < 0L || position > total) throw IOException("Position beyond end of source")
        remaining = if (dataSpec.length != C.LENGTH_UNSET.toLong()) dataSpec.length else total - position
        opened = true
        transferStarted(dataSpec)
        return remaining
    }

    override fun read(
        buffer: ByteArray,
        offset: Int,
        length: Int,
    ): Int {
        check(Looper.myLooper() != Looper.getMainLooper()) { "Media3 DataSource must run off the main thread" }
        if (uri?.let(isSessionActive) != true) throw IOException("Stream session is closed")
        if (length == 0) return 0
        if (remaining == 0L) return C.RESULT_END_OF_INPUT
        val count = minOf(length.toLong(), remaining).toInt()
        val bytes = runBlocking(Dispatchers.IO) { source.readAt(fileId, position, count) }
        if (bytes.isEmpty()) return C.RESULT_END_OF_INPUT
        bytes.copyInto(buffer, offset)
        position += bytes.size
        remaining -= bytes.size
        bytesTransferred(bytes.size)
        return bytes.size
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        uri = null
        fileId = ""
        if (opened) {
            opened = false
            transferEnded()
        }
    }
}
