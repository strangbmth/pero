package com.inknotebook.core.inkrendering.di

import com.inknotebook.core.inkrendering.brush.BrushPresetProvider
import com.inknotebook.core.inkrendering.brush.StockBrushPresetProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object InkRenderingModule {

    @Provides
    @Singleton
    fun provideBrushPresetProvider(): BrushPresetProvider = StockBrushPresetProvider()
}
