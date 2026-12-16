package app.tgcloud.core.transfer.di

import android.content.Context
import app.tgcloud.core.transfer.api.SystemRequirements
import app.tgcloud.core.transfer.data.AndroidSystemRequirements
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
public object SystemRequirementsModule {
    @Provides
    @Singleton
    public fun provideSystemRequirements(
        @ApplicationContext context: Context,
    ): SystemRequirements = AndroidSystemRequirements(context)
}
