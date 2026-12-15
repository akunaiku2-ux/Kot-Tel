package app.tgcloud.core.fetch.di

import app.tgcloud.core.fetch.api.LinkFetchController
import app.tgcloud.core.fetch.api.LinkFetchControllerImpl
import app.tgcloud.core.transfer.api.TransferController
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
public object FetchModule {
    private const val MAX_FETCH_DURATION_HOURS = 6L

    @Provides @Singleton
    public fun client(): OkHttpClient =
        OkHttpClient
            .Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .callTimeout(MAX_FETCH_DURATION_HOURS, TimeUnit.HOURS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

    @Provides @Singleton
    public fun controller(transfers: TransferController): LinkFetchController = LinkFetchControllerImpl(transfers)
}
