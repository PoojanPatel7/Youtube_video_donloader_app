package com.poojan.yt_downloader.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poojan.yt_downloader.data.FormatOption
import com.poojan.yt_downloader.ui.theme.*

/**
 * A single format selection card — BIGGER layout with prominent quality badge and size.
 */
@Composable
fun FormatCard(
    format: FormatOption,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) AppleBlue else BorderSubtle,
        animationSpec = tween(200),
        label = "borderColor",
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            // Top row: BIG badge + vcodec
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // ── BIG Color badge ──
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = format.color,
                ) {
                    Text(
                        text = " ${format.badge} ",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

                if (format.vcodec.isNotEmpty()) {
                    Text(
                        text = format.vcodec,
                        style = MaterialTheme.typography.bodySmall,
                        color = DimGrey,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── Format label (BIGGER) ──
            Text(
                text = format.label,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(4.dp))

            // ── Size prominently displayed ──
            if (format.size.isNotEmpty() && format.size != "—") {
                Text(
                    text = format.size,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Emerald,
                )
                Spacer(modifier = Modifier.height(2.dp))
            }

            // ── Metadata line: fps · bitrate ──
            val parts = listOfNotNull(
                format.fps.takeIf { it.isNotEmpty() },
                format.bitrate.takeIf { it.isNotEmpty() },
            )
            if (parts.isNotEmpty()) {
                Text(
                    text = parts.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ── Select button ──
            val btnContainerColor by animateColorAsState(
                targetValue = if (isSelected) AppleBlueDim else Color.Transparent,
                animationSpec = tween(200),
                label = "btnColor",
            )
            val btnTextColor by animateColorAsState(
                targetValue = if (isSelected) AppleBlueHi else TextSecondary,
                animationSpec = tween(200),
                label = "btnTextColor",
            )
            val btnBorderColor by animateColorAsState(
                targetValue = if (isSelected) AppleBlue else BorderSubtle,
                animationSpec = tween(200),
                label = "btnBorderColor",
            )

            OutlinedButton(
                onClick = onSelect,
                modifier = Modifier.fillMaxWidth().height(36.dp),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, btnBorderColor),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = btnContainerColor,
                    contentColor = btnTextColor,
                ),
                contentPadding = PaddingValues(0.dp),
            ) {
                Text(
                    text = if (isSelected) "✓ Selected" else "Select",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}
