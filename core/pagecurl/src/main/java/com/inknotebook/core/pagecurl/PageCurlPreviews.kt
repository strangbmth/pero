package com.inknotebook.core.pagecurl

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview

@Preview(showBackground = true, widthDp = 600, heightDp = 800, name = "PageCurlHost Preview")
@Composable
private fun PageCurlHostPreview() {
    MaterialTheme {
        PageCurlHost(
            pageCount = 2,
            currentPageIndex = 0,
            backPageColor = Color(0xFFF3EFE3),
            soundEnabled = false,
            soundIds = null,
            isZoomedIn = { false },
            isFingerFallbackActive = { false },
            onPageSelected = {},
            onAppendNewPage = {}
        ) { pageIndex ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFF3EFE3)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Страница ${pageIndex + 1}",
                    style = MaterialTheme.typography.headlineMedium
                )
            }
        }
    }
}
