package app.tgcloud.core.transfer.di

import app.tgcloud.core.transfer.api.NetworkPolicy
import app.tgcloud.core.transfer.api.TransferController
import app.tgcloud.core.transfer.api.TransferGateway
import app.tgcloud.core.transfer.data.AndroidNetworkPolicy
import app.tgcloud.core.transfer.data.TransferControllerImpl
import app.tgcloud.core.transfer.data.UnavailableTransferGateway
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
public abstract class TransferBindings {
    @Binds
    @Singleton
    public abstract fun bindNetworkPolicy(impl: AndroidNetworkPolicy): NetworkPolicy

    @Binds
    @Singleton
    public abstract fun bindGateway(impl: UnavailableTransferGateway): TransferGateway

    @Binds
    @Singleton
    public abstract fun bindController(impl: TransferControllerImpl): TransferController
}
