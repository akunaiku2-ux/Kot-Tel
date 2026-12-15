package app.tgcloud.core.testing

import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine

/** Runs the immediate suspending fakes without adding a coroutine runtime dependency to production APIs. */
internal fun <T> runImmediate(block: suspend () -> T): T {
    var result: Result<T>? = null
    block.startCoroutine(
        object : Continuation<T> {
            override val context = EmptyCoroutineContext

            override fun resumeWith(resumeResult: Result<T>): Unit {
                result = resumeResult
            }
        },
    )
    return checkNotNull(result) { "This helper only supports non-suspending contract fakes." }.getOrThrow()
}
