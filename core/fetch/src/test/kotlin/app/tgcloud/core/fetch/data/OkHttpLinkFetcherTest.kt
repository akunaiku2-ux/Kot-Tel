package app.tgcloud.core.fetch.data

import app.tgcloud.core.fetch.api.LinkRequest
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

public class OkHttpLinkFetcherTest {
    @Test
    public fun streamsResponseMetadataAndBytesToSink() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setHeader("Content-Disposition", "attachment; filename=legacy.mp4; filename*=UTF-8''clip%20final.mp4")
                .setHeader("Accept-Ranges", "bytes")
                .setHeader("Content-Type", "video/mp4")
                .setBody("abcdefgh"),
        )
        server.start()
        try {
            val sink = RecordingSink()
            val result = OkHttpLinkFetcher(OkHttpClient()).fetch(
                LinkRequest(server.url("/video").toString(), "folder"),
                sink,
            )

            assertEquals(FetchResult("clip final.mp4", "video/mp4", 8L, true), result)
            assertEquals("clip final.mp4", sink.fileName)
            assertEquals(8L, sink.declaredLength)
            assertEquals("abcdefgh", sink.bytes.clone().readUtf8())
            assertEquals(listOf(0L), sink.offsets)
            assertEquals(result, sink.completedResult)
            assertFalse(sink.discarded)
            assertEquals("identity", server.takeRequest().getHeader("Accept-Encoding"))
        } finally {
            server.shutdown()
        }
    }

    @Test
    public fun rejectsDeclaredOversizeBeforeBeginningSink() = runBlocking {
        val server = MockWebServer()
        server.enqueue(MockResponse().setBody("12345"))
        server.start()
        try {
            val sink = RecordingSink(discardFailure = IOException("cleanup failed"))
            val failure = captureIoFailure {
                OkHttpLinkFetcher(OkHttpClient()).fetch(
                    LinkRequest(server.url("/large").toString(), "folder", maxBytes = 4L),
                    sink,
                )
            }

            assertTrue(failure.message.orEmpty().contains("size limit"))
            assertEquals("cleanup failed", failure.suppressed.single().message)
            assertNull(sink.fileName)
            assertTrue(sink.discarded)
        } finally {
            server.shutdown()
        }
    }

    @Test
    public fun discardsSinkWhenBeginFails() = runBlocking {
        val server = MockWebServer()
        server.enqueue(MockResponse().setBody("payload"))
        server.start()
        try {
            val sink = RecordingSink(beginFailure = IOException("sink initialization failed"))
            val failure = captureIoFailure {
                OkHttpLinkFetcher(OkHttpClient()).fetch(
                    LinkRequest(server.url("/begin").toString(), "folder"),
                    sink,
                )
            }

            assertEquals("sink initialization failed", failure.message)
            assertEquals("begin", sink.fileName)
            assertTrue(sink.discarded)
        } finally {
            server.shutdown()
        }
    }

    @Test
    public fun enforcesLimitWhenChunkedLengthIsUnknown() = runBlocking {
        val server = MockWebServer()
        server.enqueue(MockResponse().setChunkedBody(Buffer().writeUtf8("abcdef"), 2))
        server.start()
        try {
            val sink = RecordingSink()
            val failure = captureIoFailure {
                OkHttpLinkFetcher(OkHttpClient()).fetch(
                    LinkRequest(server.url("/chunked").toString(), "folder", maxBytes = 3L),
                    sink,
                )
            }

            assertTrue(failure.message.orEmpty().contains("size limit"))
            assertNull(sink.declaredLength)
            assertEquals("ab", sink.bytes.clone().readUtf8())
            assertTrue(sink.discarded)
            assertNull(sink.completedResult)
        } finally {
            server.shutdown()
        }
    }

    @Test
    public fun rejectsUnsuccessfulResponseBeforeBeginningSink() = runBlocking {
        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(404).setBody("missing"))
        server.start()
        try {
            val sink = RecordingSink()
            val failure = captureIoFailure {
                OkHttpLinkFetcher(OkHttpClient()).fetch(
                    LinkRequest(server.url("/missing").toString(), "folder"),
                    sink,
                )
            }

            assertTrue(failure.message.orEmpty().contains("HTTP 404"))
            assertNull(sink.fileName)
            assertTrue(sink.discarded)
        } finally {
            server.shutdown()
        }
    }

    @Test
    public fun discardsSinkWhenCompletionFails() = runBlocking {
        val server = MockWebServer()
        server.enqueue(MockResponse().setBody("payload"))
        server.start()
        try {
            val sink = RecordingSink(completionFailure = IOException("sink commit failed"))
            val failure = captureIoFailure {
                OkHttpLinkFetcher(OkHttpClient()).fetch(
                    LinkRequest(server.url("/complete").toString(), "folder"),
                    sink,
                )
            }

            assertEquals("sink commit failed", failure.message)
            assertTrue(sink.discarded)
            assertEquals("payload", sink.bytes.clone().readUtf8())
        } finally {
            server.shutdown()
        }
    }

    @Test
    public fun discardsSinkWhenAppendIsCancelled() = runBlocking {
        val server = MockWebServer()
        server.enqueue(MockResponse().setBody("cancel me"))
        server.start()
        try {
            val sink = RecordingSink(
                cancelOnAppend = true,
                discardFailure = IOException("cleanup failed"),
            )
            var cancellation: CancellationException? = null
            try {
                OkHttpLinkFetcher(OkHttpClient()).fetch(
                    LinkRequest(server.url("/cancel").toString(), "folder"),
                    sink,
                )
            } catch (error: CancellationException) {
                cancellation = error
            }

            assertTrue(cancellation != null)
            assertEquals("cleanup failed", cancellation?.suppressed?.single()?.message)
            assertTrue(sink.discarded)
            assertNull(sink.completedResult)
        } finally {
            server.shutdown()
        }
    }

    @Test
    public fun rejectsRedirectChainsThatDowngradeThenReturnToHttps() {
        val insecureHop = response("http://redirect.example/file", code = 302)
        val finalResponse = response("https://cdn.example/file", prior = insecureHop)

        val failure = assertThrows(IOException::class.java) {
            FetchResponseValidator.validate("https://origin.example/start".toHttpUrl(), finalResponse)
        }

        assertTrue(failure.message.orEmpty().contains("HTTPS downgrade"))
    }

    @Test
    public fun acceptsRedirectChainsThatRemainHttps() {
        val redirect = response("https://cdn.example/file", code = 302)
        val finalResponse = response("https://cdn.example/final", prior = redirect)

        FetchResponseValidator.validate("https://origin.example/start".toHttpUrl(), finalResponse)
    }

    @Test
    public fun acceptsHttpOriginRedirectingToHttps() {
        val redirect = response("http://origin.example/start", code = 302)
        val finalResponse = response("https://cdn.example/file", prior = redirect)

        FetchResponseValidator.validate("http://origin.example/start".toHttpUrl(), finalResponse)
    }

    private fun response(url: String, prior: Response? = null, code: Int = 200): Response = Response.Builder()
        .request(Request.Builder().url(url).build())
        .protocol(Protocol.HTTP_1_1)
        .code(code)
        .message("test response")
        .priorResponse(prior)
        .build()

    private suspend fun captureIoFailure(block: suspend () -> Unit): IOException {
        try {
            block()
        } catch (error: IOException) {
            return error
        }
        throw AssertionError("Expected IOException")
    }

    private class RecordingSink(
        private val cancelOnAppend: Boolean = false,
        private val beginFailure: IOException? = null,
        private val completionFailure: IOException? = null,
        private val discardFailure: IOException? = null,
    ) : FetchSink {
        var fileName: String? = null
        var declaredLength: Long? = null
        var completedResult: FetchResult? = null
        var discarded: Boolean = false
        val bytes = Buffer()
        val offsets = mutableListOf<Long>()

        override suspend fun begin(fileName: String, contentType: String?, declaredLength: Long?) {
            this.fileName = fileName
            this.declaredLength = declaredLength
            beginFailure?.let { throw it }
        }

        override suspend fun append(offset: Long, bytes: ByteArray, length: Int) {
            if (cancelOnAppend) throw CancellationException("test cancellation")
            offsets.add(offset)
            this.bytes.write(bytes, 0, length)
        }

        override suspend fun complete(result: FetchResult) {
            completedResult = result
            completionFailure?.let { throw it }
        }

        override suspend fun discard() {
            discarded = true
            discardFailure?.let { throw it }
        }
    }
}
