package app.tgcloud.core.torrent.di

import app.tgcloud.core.torrent.api.TorrentController
import app.tgcloud.core.torrent.api.TorrentEngine
import app.tgcloud.core.torrent.data.TorrentControllerImpl
import app.tgcloud.core.torrent.data.UnsupportedTorrentEngine
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
public abstract class TorrentModule {
    @Binds @Singleton
    public abstract fun bindEngine(engine: UnsupportedTorrentEngine): TorrentEngine

    @Binds @Singleton
    public abstract fun bindController(controller: TorrentControllerImpl): TorrentController
}
