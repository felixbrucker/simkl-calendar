package com.felixbrucker.simklcalendar.ui.composable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkOut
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
import androidx.compose.ui.graphics.TransformOrigin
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
fun TopAppBarDownloadProgress(
    inProgressDownloads: InProgressDownloadsMetrics,
    totalBytes: Long,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(300, easing = FastOutSlowInEasing)) +
                expandIn(expandFrom = Alignment.Center, animationSpec = tween(300, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0f, transformOrigin = TransformOrigin(0.5f, 0.5f), animationSpec = tween(300, easing = FastOutSlowInEasing)),
        exit = fadeOut(animationSpec = tween(300, easing = FastOutSlowInEasing)) +
               shrinkOut(shrinkTowards = Alignment.Center, animationSpec = tween(300, easing = FastOutSlowInEasing)) +
               scaleOut(targetScale = 0f, transformOrigin = TransformOrigin(0.5f, 0.5f), animationSpec = tween(300, easing = FastOutSlowInEasing)),
        modifier = modifier,
    ) {
        val downloadedBytes = inProgressDownloads.downloadedBytes.coerceAtMost(totalBytes)
        val progress = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
        val animatedProgress by animateFloatAsState(
            targetValue = progress,
            animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
            label = "topbar_download_progress",
        )
        val percentage = (progress * 100).toInt()

        val downloadedStr = downloadedBytes.formatBytes()
        val totalStr = totalBytes.formatBytes()
        val sizeText = "$downloadedStr / $totalStr"

        val downloadSpeed = inProgressDownloads.downloadSpeed
        val remainingBytes = inProgressDownloads.remainingSizeBytes
        val speedEtaText = if (downloadSpeed > 0L) {
            val speedStr = "${downloadSpeed.formatBytes()}/s"
            val etaStr = if (remainingBytes > 0L) {
                val remainingSeconds = (remainingBytes / downloadSpeed.toDouble()).toLong()
                DateUtil.formatDuration(remainingSeconds)
            } else null
            if (etaStr != null) "$speedStr • ETA: $etaStr" else speedStr
        } else null

        val itemsText = "${inProgressDownloads.itemCount} / ${inProgressDownloads.totalItemCount} items"
        val leftText = "$sizeText • $itemsText"

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp),
            verticalArrangement = Arrangement.spacedBy((-12).dp),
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
                        maxLines = 1
                    )
                }
            }
        }
    }
}
