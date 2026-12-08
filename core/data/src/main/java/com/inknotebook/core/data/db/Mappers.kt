package com.inknotebook.core.data.db

import com.inknotebook.core.data.db.entity.NotebookEntity
import com.inknotebook.core.data.db.entity.PageEmbedEntity
import com.inknotebook.core.data.db.entity.PageEntity
import com.inknotebook.core.data.db.entity.PageWithContentRelation
import com.inknotebook.core.data.db.entity.StrokeEntity
import com.inknotebook.core.data.model.CoverTexture
import com.inknotebook.core.data.model.EmbedType
import com.inknotebook.core.data.model.Notebook
import com.inknotebook.core.data.model.Page
import com.inknotebook.core.data.model.PageEmbed
import com.inknotebook.core.data.model.PageWithContent
import com.inknotebook.core.data.model.PaperStyle
import com.inknotebook.core.data.model.RulingTemplate
import com.inknotebook.core.data.model.StoredStroke

internal fun NotebookEntity.toDomain(): Notebook = Notebook(
    id = id,
    title = title,
    coverColorArgb = coverColorArgb,
    coverTexture = CoverTexture.fromId(coverTexture),
    logoUri = logoUri,
    paperStyle = PaperStyle.fromId(paperStyle),
    rulingTemplate = RulingTemplate.fromId(rulingTemplate),
    sortOrder = sortOrder,
    isFavorite = isFavorite,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

internal fun Notebook.toEntity(): NotebookEntity = NotebookEntity(
    id = id,
    title = title,
    coverColorArgb = coverColorArgb,
    coverTexture = coverTexture.id,
    logoUri = logoUri,
    paperStyle = paperStyle.id,
    rulingTemplate = rulingTemplate.id,
    sortOrder = sortOrder,
    isFavorite = isFavorite,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

internal fun PageEntity.toDomain(): Page = Page(
    id = id,
    notebookId = notebookId,
    pageIndex = pageIndex,
    title = title,
    widthPx = widthPx,
    heightPx = heightPx,
    ocrText = ocrText,
    ocrDirty = ocrDirty,
    ocrUpdatedAtMillis = ocrUpdatedAtMillis,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

internal fun Page.toEntity(): PageEntity = PageEntity(
    id = id,
    notebookId = notebookId,
    pageIndex = pageIndex,
    title = title,
    widthPx = widthPx,
    heightPx = heightPx,
    ocrText = ocrText,
    ocrDirty = ocrDirty,
    ocrUpdatedAtMillis = ocrUpdatedAtMillis,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

internal fun StrokeEntity.toDomain(): StoredStroke = StoredStroke(
    id = id,
    pageId = pageId,
    orderIndex = orderIndex,
    brushPresetId = brushPresetId,
    colorArgb = colorArgb,
    sizePx = sizePx,
    pressureSensitivity = pressureSensitivity,
    thicknessScale = thicknessScale,
    inputBatchBytes = strokeInputBlob,
    createdAtMillis = createdAtMillis
)

internal fun StoredStroke.toEntity(): StrokeEntity = StrokeEntity(
    id = id,
    pageId = pageId,
    orderIndex = orderIndex,
    brushPresetId = brushPresetId,
    colorArgb = colorArgb,
    sizePx = sizePx,
    pressureSensitivity = pressureSensitivity,
    thicknessScale = thicknessScale,
    strokeInputBlob = inputBatchBytes,
    createdAtMillis = createdAtMillis
)

internal fun PageEmbedEntity.toDomain(): PageEmbed = PageEmbed(
    id = id,
    pageId = pageId,
    type = EmbedType.fromId(type),
    uri = uri,
    pdfPageIndex = pdfPageIndex,
    x = x,
    y = y,
    width = width,
    height = height,
    zOrder = zOrder,
    createdAtMillis = createdAtMillis
)

internal fun PageEmbed.toEntity(): PageEmbedEntity = PageEmbedEntity(
    id = id,
    pageId = pageId,
    type = type.id,
    uri = uri,
    pdfPageIndex = pdfPageIndex,
    x = x,
    y = y,
    width = width,
    height = height,
    zOrder = zOrder,
    createdAtMillis = createdAtMillis
)

internal fun PageWithContentRelation.toDomain(): PageWithContent = PageWithContent(
    page = page.toDomain(),
    strokes = strokes.sortedBy { it.orderIndex }.map { it.toDomain() },
    embeds = embeds.sortedBy { it.zOrder }.map { it.toDomain() }
)
