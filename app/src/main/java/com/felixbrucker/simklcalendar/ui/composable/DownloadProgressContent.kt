package com.felixbrucker.simklcalendar.ui.composable

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.felixbrucker.simklcalendar.data.repository.InProgressDownloadsMetrics
import com.felixbrucker.simklcalendar.data.util.DateUtil
import com.felixbrucker.simklcalendar.extensions.formatBytes
import com.felixbrucker.simklcalendar.ui.theme.InProgressOrange
import com.felixbrucker.simklcalendar.ui.theme.TextPrimary

@Composable
fun DownloadProgressContent(
    inProgressDownloads: InProgressDownloadsMetrics,
    totalBytes: Long,
    modifier: Modifier = Modifier,
) {
    val downloadedBytes = inProgressDownloads.downloadedBytes.coerceAtMost(totalBytes)
    val progress = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "topbar_download_progress",
    )
    val percentage = (progress * 100).toInt()

    val sizeText = "${downloadedBytes.formatBytes()} / ${totalBytes.formatBytes()}"
    val itemsText = "${inProgressDownloads.itemCount} / ${inProgressDownloads.totalItemCount} items"
    val leftText = "$sizeText • $itemsText"
    val speedEtaText = formatSpeedEtaText(
        speed = inProgressDownloads.downloadSpeed,
        remainingBytes = inProgressDownloads.remainingSizeBytes,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp),
        verticalArrangement = Arrangement.spacedBy((-12).dp),
    ) {
        ProgressBarRow(
            animatedProgress = animatedProgress,
            percentage = percentage,
        )
        ProgressDetailsRow(
            leftText = leftText,
            speedEtaText = speedEtaText,
        )
    }
}

@Composable
private fun ProgressBarRow(
    animatedProgress: Float,
    percentage: Int,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = InProgressOrange,
            trackColor = InProgressOrange.copy(alpha = 0.25f),
            drawStopIndicator = {},
        )
        Text(
            text = "$percentage%",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = InProgressOrange,
        )
    }
}

@Composable
private fun ProgressDetailsRow(
    leftText: String,
    speedEtaText: String?,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = leftText,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (speedEtaText != null) {
            Text(
                text = speedEtaText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
            )
        }
    }
}

private fun formatSpeedEtaText(
    speed: Long,
    remainingBytes: Long,
): String? {
    if (speed <= 0L) return null
    val speedStr = "${speed.formatBytes()}/s"
    val etaStr = if (remainingBytes > 0L) {
        val remainingSeconds = (remainingBytes / speed.toDouble()).toLong()
        DateUtil.formatDuration(remainingSeconds)
    } else null
    return if (etaStr != null) "$speedStr • ETA: $etaStr" else speedStr
}
