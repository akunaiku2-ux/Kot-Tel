package app.tgcloud.core.transfer.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import app.tgcloud.core.transfer.worker.TransferDrainWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

public interface TransferWorkScheduler {
    public fun schedule()

    public fun cancel()
}

@Singleton
public class WorkManagerTransferScheduler
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : TransferWorkScheduler {
        override fun schedule() {
            val request =
                OneTimeWorkRequestBuilder<TransferDrainWorker>()
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                    .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                    .build()
            WorkManager
                .getInstance(context)
                .enqueueUniqueWork(UNIQUE_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
        }

        override fun cancel() {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_NAME)
        }

        private companion object {
            const val UNIQUE_NAME = "tgcloud-transfer-drain"
        }
    }
