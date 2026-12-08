package com.inknotebook.app.di

import com.inknotebook.app.R
import com.inknotebook.core.pagecurl.PageTurnSoundIds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun providePageTurnSoundIds(): PageTurnSoundIds = PageTurnSoundIds(
        fastRustleResId = R.raw.page_flip_fast,
        deepTurnResId = R.raw.page_flip_deep
    )
}
