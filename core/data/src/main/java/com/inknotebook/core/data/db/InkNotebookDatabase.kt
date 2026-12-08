package com.inknotebook.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.inknotebook.core.data.db.dao.NotebookDao
import com.inknotebook.core.data.db.dao.PageDao
import com.inknotebook.core.data.db.dao.PageEmbedDao
import com.inknotebook.core.data.db.dao.StrokeDao
import com.inknotebook.core.data.db.entity.NotebookEntity
import com.inknotebook.core.data.db.entity.PageEmbedEntity
import com.inknotebook.core.data.db.entity.PageEntity
import com.inknotebook.core.data.db.entity.StrokeEntity

@Database(
    entities = [
        NotebookEntity::class,
        PageEntity::class,
        StrokeEntity::class,
        PageEmbedEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class InkNotebookDatabase : RoomDatabase() {
    abstract fun notebookDao(): NotebookDao
    abstract fun pageDao(): PageDao
    abstract fun strokeDao(): StrokeDao
    abstract fun pageEmbedDao(): PageEmbedDao
}
