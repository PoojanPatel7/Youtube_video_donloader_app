package com.poojan.yt_downloader.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.poojan.yt_downloader.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@Composable
fun VideoInfoCard(
    title: String,
    thumbnail: String,
    duration: String,
    uploader: String,
    views: Long,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MetalSlate),
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
        ) {
            // Thumbnail
            Card(
                modifier = Modifier
                    .width(140.dp)
                    .height(80.dp),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = Surface),
            ) {
                if (thumbnail.isNotEmpty()) {
                    AsyncImage(
                        model = thumbnail,
                        contentDescription = "Video thumbnail",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Text(
                            "▶",
                            style = MaterialTheme.typography.displayLarge,
                            color = DimGrey,
                            modifier = Modifier.align(androidx.compose.ui.Alignment.Center),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Video metadata
            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Compact meta line: duration · uploader · views
                val parts = mutableListOf<String>()
                if (duration.isNotEmpty()) parts.add(duration)
                if (uploader.isNotEmpty()) parts.add(uploader)
                if (views > 0) parts.add("${NumberFormat.getNumberInstance(Locale.US).format(views)} views")

                Text(
                    text = parts.joinToString("  ·  "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
