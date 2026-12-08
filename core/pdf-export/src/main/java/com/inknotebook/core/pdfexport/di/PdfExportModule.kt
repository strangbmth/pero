package com.inknotebook.core.pdfexport.di

import com.inknotebook.core.pdfexport.AndroidPdfDocumentFactory
import com.inknotebook.core.pdfexport.PdfDocumentFactory
import com.inknotebook.core.pdfexport.PdfExporter
import com.inknotebook.core.pdfexport.PdfNotebookExporter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PdfExportModule {

    @Binds
    @Singleton
    abstract fun bindPdfDocumentFactory(impl: AndroidPdfDocumentFactory): PdfDocumentFactory

    @Binds
    @Singleton
    abstract fun bindPdfExporter(impl: PdfNotebookExporter): PdfExporter
}
