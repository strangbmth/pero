package com.inknotebook.core.data.model

enum class SearchMatchSource {
    NOTEBOOK_TITLE,
    PAGE_TITLE,
    OCR_TEXT,
    DATE
}

data class SearchQuery(
    val text: String = "",
    val createdFromMillis: Long? = null,
    val createdToMillis: Long? = null,
    val updatedFromMillis: Long? = null,
    val updatedToMillis: Long? = null
) {
    val isEmpty: Boolean
        get() = text.isBlank() &&
            createdFromMillis == null &&
            createdToMillis == null &&
            updatedFromMillis == null &&
            updatedToMillis == null
}

data class NotebookSearchHit(
    val notebook: Notebook,
    val pageId: String?,
    val pageIndex: Int?,
    val matchSource: SearchMatchSource,
    val snippet: String
)
