package app.tgcloud.core.transfer.di

import app.tgcloud.core.transfer.data.TransferWorkScheduler
import app.tgcloud.core.transfer.data.WorkManagerTransferScheduler
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
public object TransferWorkModule {
    @Provides
    @Singleton
    public fun scheduler(impl: WorkManagerTransferScheduler): TransferWorkScheduler = impl
}
