package com.inknotebook.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import androidx.work.WorkManager
import com.inknotebook.core.data.db.InkNotebookDatabase
import com.inknotebook.core.data.db.dao.NotebookDao
import com.inknotebook.core.data.db.dao.PageDao
import com.inknotebook.core.data.db.dao.PageEmbedDao
import com.inknotebook.core.data.db.dao.StrokeDao
import com.inknotebook.core.data.ocr.DigitalInkModelManager
import com.inknotebook.core.data.ocr.HybridOcrIndexScheduler
import com.inknotebook.core.data.ocr.MlKitDigitalInkModelManager
import com.inknotebook.core.data.ocr.MlKitOcrRecognizer
import com.inknotebook.core.data.ocr.OcrIndexScheduler
import com.inknotebook.core.data.ocr.OcrRecognizer
import com.inknotebook.core.data.preferences.DataStoreUserPreferencesRepository
import com.inknotebook.core.data.preferences.UserPreferencesRepository
import com.inknotebook.core.data.repository.NotebookRepository
import com.inknotebook.core.data.repository.PageRepository
import com.inknotebook.core.data.repository.RoomNotebookRepository
import com.inknotebook.core.data.repository.RoomPageRepository
import com.inknotebook.core.data.repository.RoomSearchRepository
import com.inknotebook.core.data.repository.SearchRepository
import com.inknotebook.core.data.serialization.InkStrokeSerializer
import com.inknotebook.core.data.serialization.StrokeSerializer
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ink_notebook_preferences"
)

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): InkNotebookDatabase =
        Room.databaseBuilder(
            context,
            InkNotebookDatabase::class.java,
            "ink_notebook.db"
        ).build()

    @Provides
    fun provideNotebookDao(db: InkNotebookDatabase): NotebookDao = db.notebookDao()

    @Provides
    fun providePageDao(db: InkNotebookDatabase): PageDao = db.pageDao()

    @Provides
    fun provideStrokeDao(db: InkNotebookDatabase): StrokeDao = db.strokeDao()

    @Provides
    fun providePageEmbedDao(db: InkNotebookDatabase): PageEmbedDao = db.pageEmbedDao()

    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context
    ): DataStore<Preferences> = context.userPreferencesDataStore

    @Provides
    @Singleton
    fun provideWorkManager(@ApplicationContext context: Context): WorkManager =
        WorkManager.getInstance(context)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DataBindingsModule {

    @Binds
    @Singleton
    abstract fun bindStrokeSerializer(impl: InkStrokeSerializer): StrokeSerializer

    @Binds
    @Singleton
    abstract fun bindUserPreferencesRepository(
        impl: DataStoreUserPreferencesRepository
    ): UserPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindNotebookRepository(impl: RoomNotebookRepository): NotebookRepository

    @Binds
    @Singleton
    abstract fun bindPageRepository(impl: RoomPageRepository): PageRepository

    @Binds
    @Singleton
    abstract fun bindSearchRepository(impl: RoomSearchRepository): SearchRepository

    @Binds
    @Singleton
    abstract fun bindDigitalInkModelManager(
        impl: MlKitDigitalInkModelManager
    ): DigitalInkModelManager

    @Binds
    @Singleton
    abstract fun bindOcrRecognizer(impl: MlKitOcrRecognizer): OcrRecognizer

    @Binds
    @Singleton
    abstract fun bindOcrIndexScheduler(
        impl: HybridOcrIndexScheduler
    ): OcrIndexScheduler
}
