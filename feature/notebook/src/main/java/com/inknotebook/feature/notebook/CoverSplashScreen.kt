package com.inknotebook.feature.notebook

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.inknotebook.core.data.model.Notebook
import com.inknotebook.core.inkrendering.cover.BookOpenReveal

@Composable
fun CoverSplashScreen(
    notebook: Notebook,
    onBackToLibrary: () -> Unit,
    onOpened: () -> Unit,
    modifier: Modifier = Modifier,
    animationsEnabled: Boolean = true
) {
    var isOpening by remember(notebook.id) { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackToLibrary) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "В библиотеку"
                    )
                }
                Text(
                    text = "${notebook.paperStyle.displayNameRu} • ${notebook.rulingTemplate.displayNameRu}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clickable(
                        enabled = !isOpening,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        isOpening = true
                    },
                contentAlignment = Alignment.Center
            ) {
                BookOpenReveal(
                    title = notebook.title,
                    coverColorArgb = notebook.coverColorArgb,
                    coverTexture = notebook.coverTexture,
                    logoUri = notebook.logoUri,
                    paperStyle = notebook.paperStyle,
                    isOpening = isOpening,
                    onOpened = onOpened,
                    animationsEnabled = animationsEnabled,
                    modifier = Modifier
                        .widthIn(max = 380.dp)
                        .padding(vertical = 24.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Нажмите на обложку, чтобы открыть блокнот",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { isOpening = true },
                    enabled = !isOpening
                ) {
                    Text("Открыть")
                }
            }
        }
    }
}
