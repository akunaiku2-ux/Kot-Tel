package app.tgcloud.core.stream.di

import app.tgcloud.core.stream.api.PartRangeSource
import app.tgcloud.core.stream.api.StreamSessionManager
import app.tgcloud.core.stream.data.LoopbackStreamManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.io.IOException
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
public object StreamModule {
    @Provides @Singleton
    public fun provideRangeSource(): PartRangeSource =
        object : PartRangeSource {
            override suspend fun size(fileId: String): Long = throw IOException("Agen A range adapter is not connected")

            override suspend fun readAt(
                fileId: String,
                offset: Long,
                length: Int,
            ): ByteArray = throw IOException("Agen A range adapter is not connected")
        }

    @Provides @Singleton
    public fun provideManager(source: PartRangeSource): StreamSessionManager = LoopbackStreamManager(source)
}
