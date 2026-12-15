package app.tgcloud.core.cache.di

import android.content.Context
import androidx.room.Room
import app.tgcloud.core.cache.api.CacheController
import app.tgcloud.core.cache.api.CacheManager
import app.tgcloud.core.cache.data.CacheDao
import app.tgcloud.core.cache.data.CacheDatabase
import app.tgcloud.core.cache.data.CacheStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
public object CacheModule {
    @Provides
    @Singleton
    public fun database(
        @ApplicationContext context: Context,
    ): CacheDatabase = Room.databaseBuilder(context, CacheDatabase::class.java, "cache.db").build()

    @Provides
    public fun dao(database: CacheDatabase): CacheDao = database.cacheDao()

    @Provides
    public fun cacheManager(store: CacheStore): CacheManager = store

    @Provides
    public fun cacheController(store: CacheStore): CacheController = store
}
