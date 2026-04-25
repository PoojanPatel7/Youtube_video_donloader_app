package com.poojan.yt_downloader.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.poojan.yt_downloader.data.FormatOption
import com.poojan.yt_downloader.data.FormatType
import com.poojan.yt_downloader.ui.theme.*

@Composable
fun FormatGrid(
    formats: List<FormatOption>,
    selectedFormat: FormatOption?,
    onSelectFormat: (FormatOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    val videoFormats = formats.filter { it.type == FormatType.VIDEO }
    val audioFormats = formats.filter { it.type == FormatType.AUDIO }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MetalSlate),
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("SELECT QUALITY", style = MaterialTheme.typography.titleMedium, color = TextTertiary)
            Spacer(Modifier.height(12.dp))

            if (videoFormats.isNotEmpty()) {
                GridContent(videoFormats, selectedFormat, onSelectFormat)
            }

            if (audioFormats.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text("AUDIO ONLY", style = MaterialTheme.typography.titleMedium, color = TextTertiary)
                Spacer(Modifier.height(12.dp))
                GridContent(audioFormats, selectedFormat, onSelectFormat)
            }
        }
    }
}

@Composable
private fun GridContent(
    formats: List<FormatOption>,
    selectedFormat: FormatOption?,
    onSelectFormat: (FormatOption) -> Unit,
) {
    val cols = 2
    val rows = (formats.size + cols - 1) / cols
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (c in 0 until cols) {
                    val i = r * cols + c
                    if (i < formats.size) {
                        FormatCard(
                            format = formats[i],
                            isSelected = selectedFormat == formats[i],
                            onSelect = { onSelectFormat(formats[i]) },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
