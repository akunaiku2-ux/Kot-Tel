package app.tgcloud.core.transfer.worker

import android.content.Context
import androidx.room.Room
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import app.tgcloud.core.transfer.data.TransferDatabase
import kotlinx.coroutines.CancellationException

/** Re-queues interrupted records after process death/reboot; engine execution is separately scheduled. */
public class TransferResumeWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result =
        try {
            val database = Room.databaseBuilder(applicationContext, TransferDatabase::class.java, "transfer.db").build()
            database.use { db ->
                db.transferDao().interrupted().forEach { job ->
                    db.transferDao().transition(job.id, job.state.name, "QUEUED", System.currentTimeMillis())
                }
            }
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Result.retry()
        }
}
