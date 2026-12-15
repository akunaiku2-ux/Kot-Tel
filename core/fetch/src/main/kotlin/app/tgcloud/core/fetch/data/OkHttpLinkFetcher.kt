package app.tgcloud.core.fetch.data

import app.tgcloud.core.fetch.algorithm.ContentDispositionFileName
import app.tgcloud.core.fetch.algorithm.safeFileName
import app.tgcloud.core.fetch.api.LinkRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

public data class FetchResult(
    val fileName: String,
    val contentType: String?,
    val bytes: Long,
    val supportsRanges: Boolean,
)

public interface FetchSink {
    public suspend fun begin(fileName: String, contentType: String?, declaredLength: Long?)

    public suspend fun append(offset: Long, bytes: ByteArray, length: Int)

    public suspend fun complete(result: FetchResult)

    public suspend fun discard()
}

@Singleton
public class OkHttpLinkFetcher @Inject constructor(private val client: OkHttpClient) {
    @Suppress("TooGenericExceptionCaught")
    public suspend fun fetch(request: LinkRequest, sink: FetchSink): FetchResult = withContext(Dispatchers.IO) {
        require(request.maxBytes > 0L)
        val parsed = request.url.toHttpUrlOrNull() ?: throw IOException("Invalid HTTP URL")
        require(parsed.scheme.lowercase(Locale.ROOT) in setOf("http", "https"))
        val response = execute(parsed)
        try {
            consumeResponse(request, sink, parsed, response)
        } catch (cancelled: CancellationException) {
            discardAfterFailure(sink, cancelled)
            throw cancelled
        } catch (error: Exception) {
            discardAfterFailure(sink, error)
            throw error
        } finally {
            response.close()
        }
    }

    private suspend fun discardAfterFailure(sink: FetchSink, failure: Exception) {
        try {
            withContext(NonCancellable) { sink.discard() }
        } catch (discardError: Exception) {
            if (discardError !== failure) failure.addSuppressed(discardError)
        }
    }

    private fun execute(url: HttpUrl): Response = client
        .newCall(
            Request
                .Builder()
                .url(url)
                .header("Accept-Encoding", "identity")
                .build(),
        ).execute()

    private suspend fun consumeResponse(
        request: LinkRequest,
        sink: FetchSink,
        url: HttpUrl,
        response: Response,
    ): FetchResult {
        validateResponse(url, response)
        val declared = response.body.contentLength().takeIf { it >= 0L }
        validateDeclaredLength(declared, request.maxBytes)
        val fileName = responseFileName(request, url, response)
        val contentType = response.body.contentType()?.toString()
        val supportsRanges = response.header("Accept-Ranges")?.equals("bytes", ignoreCase = true) == true
        sink.begin(fileName, contentType, declared)
        val total = copyResponseBody(request, sink, response)
        val result = FetchResult(fileName, contentType, total, supportsRanges)
        sink.complete(result)
        return result
    }

    private fun responseFileName(request: LinkRequest, url: HttpUrl, response: Response): String = safeFileName(
        request.displayName ?: ContentDispositionFileName.parse(response.header("Content-Disposition")),
        url.pathSegments.lastOrNull().orEmpty().ifBlank { "download" },
    )

    private fun validateResponse(url: HttpUrl, response: Response) = FetchResponseValidator.validate(url, response)

    private fun validateDeclaredLength(declared: Long?, maxBytes: Long) {
        if (declared != null && declared > maxBytes) {
            throw IOException("Remote file exceeds configured size limit")
        }
    }

    private suspend fun copyResponseBody(request: LinkRequest, sink: FetchSink, response: Response): Long {
        val buffer = ByteArray(BUFFER_BYTES)
        var total = 0L
        response.body.byteStream().use { input ->
            while (true) {
                coroutineContext.ensureActive()
                val count = input.read(buffer)
                if (count < 0) break
                total = Math.addExact(total, count.toLong())
                if (total > request.maxBytes) throw IOException("Remote file exceeds configured size limit")
                sink.append(total - count, buffer, count)
            }
        }
        return total
    }

    private companion object {
        const val BUFFER_BYTES = 256 * 1024
    }
}

internal object FetchResponseValidator {
    internal fun validate(url: HttpUrl, response: Response) {
        if (url.isHttps && hasInsecureRedirectHop(response)) {
            throw IOException("Refusing HTTPS downgrade redirect")
        }
        if (!response.isSuccessful) throw IOException("Remote server returned HTTP ${response.code}")
    }

    private fun hasInsecureRedirectHop(response: Response): Boolean {
        var current: Response? = response
        while (current != null) {
            if (!current.request.url.isHttps) return true
            current = current.priorResponse
        }
        return false
    }
}
