package com.inknotebook.feature.library.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.inknotebook.core.data.model.NotebookSearchHit
import com.inknotebook.core.data.model.SearchMatchSource

@Composable
fun SearchResultsList(
    hits: List<NotebookSearchHit>,
    onHitClick: (NotebookSearchHit) -> Unit,
    modifier: Modifier = Modifier
) {
    if (hits.isEmpty()) {
        Column(
            modifier = modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Ничего не найдено",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Поиск ищет по названиям блокнотов, страниц, рукописному тексту (OCR) и датам.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(hits) { hit ->
            val (badgeLabel, icon) = when (hit.matchSource) {
                SearchMatchSource.NOTEBOOK_TITLE -> "Блокнот" to Icons.Rounded.Book
                SearchMatchSource.PAGE_TITLE -> "Страница ${(hit.pageIndex ?: 0) + 1}" to Icons.Rounded.Description
                SearchMatchSource.OCR_TEXT -> "Рукописный текст • Стр. ${(hit.pageIndex ?: 0) + 1}" to Icons.Rounded.AutoAwesome
                SearchMatchSource.DATE -> "По дате" to Icons.Rounded.CalendarToday
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onHitClick(hit) }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = hit.notebook.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        AssistChip(
                            onClick = { onHitClick(hit) },
                            leadingIcon = { Icon(icon, contentDescription = null) },
                            label = { Text(badgeLabel) }
                        )
                    }
                    if (hit.snippet.isNotBlank() && hit.matchSource != SearchMatchSource.NOTEBOOK_TITLE) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = hit.snippet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
