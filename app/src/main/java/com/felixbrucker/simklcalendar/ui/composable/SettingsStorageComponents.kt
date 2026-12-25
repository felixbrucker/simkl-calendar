package com.felixbrucker.simklcalendar.ui.composable

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.felixbrucker.simklcalendar.data.model.SizeUnit
import com.felixbrucker.simklcalendar.data.preferences.StoragePreferences
import com.felixbrucker.simklcalendar.data.repository.InProgressDownloadsMetrics
import com.felixbrucker.simklcalendar.data.repository.StorageCategoryMetrics
import com.felixbrucker.simklcalendar.data.util.DateUtil
import com.felixbrucker.simklcalendar.extensions.formatBytes
import com.felixbrucker.simklcalendar.ui.icons.EmergencyHome
import com.felixbrucker.simklcalendar.ui.theme.ImageCacheBlue
import com.felixbrucker.simklcalendar.ui.theme.GreenSuccess
import com.felixbrucker.simklcalendar.ui.theme.InProgressOrange
import com.felixbrucker.simklcalendar.ui.theme.OutlineGrey
import com.felixbrucker.simklcalendar.ui.theme.OutlineVariant
import com.felixbrucker.simklcalendar.ui.theme.PurpleLight
import com.felixbrucker.simklcalendar.ui.theme.SurfaceContainer
import com.felixbrucker.simklcalendar.ui.theme.TextPrimary
import com.felixbrucker.simklcalendar.ui.theme.TextSubtle
import com.felixbrucker.simklcalendar.ui.theme.YellowWarning
import com.felixbrucker.simklcalendar.ui.viewmodel.SettingsViewModel

@Composable
fun SettingsStorageCategorySection(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val storageMetricsState by viewModel.storageMetrics.collectAsState()
    val storagePrefs by viewModel.storagePreferences.collectAsState()
    var showClearDialog by remember { mutableStateOf(false) }
    var showWarningDialog by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshStorageMetrics()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SettingsStorageManagerCard(
            metricsState = storageMetricsState,
            onOpenClearDialog = { showClearDialog = true },
            onOpenWarningDialog = { showWarningDialog = true }
        )

        SettingsStorageConfigCard(
            storagePrefs = storagePrefs,
            onUpdateRetainSpace = { value: Double, unit: SizeUnit ->
                viewModel.updateRetainFreeSpace(value, unit)
            }
        )
    }

    if (showClearDialog) {
        SettingsClearCacheDialog(
            onDismiss = { showClearDialog = false },
            onClearImageCache = {
                viewModel.clearImageCache()
                showClearDialog = false
            },
            onClearMediaItemCache = {
                viewModel.clearMediaItemCache()
                showClearDialog = false
            },
            onClearAll = {
                viewModel.clearAllCaches()
                showClearDialog = false
            }
        )
    }

    if (showWarningDialog) {
        SettingsStorageWarningDialog(
            onDismiss = { showWarningDialog = false }
        )
    }
}

@Composable
private fun SettingsStorageManagerCard(
    metricsState: com.felixbrucker.simklcalendar.ui.viewmodel.StorageMetricsUiState,
    onOpenClearDialog: () -> Unit,
    onOpenWarningDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
        border = BorderStroke(1.dp, OutlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingsDeviceStorageHeaderRow(
                isNearRetainSpace = metricsState.isNearRetainSpace,
                onOpenWarningDialog = onOpenWarningDialog
            )

            val metrics = metricsState.metrics
            if (metricsState.isLoading || metrics == null) {
                SettingsStorageSkeletonContent()
            } else {
                SettingsStorageSegmentedProgressBar(metrics = metrics)
                SettingsStorageUsageSubLabels(metrics = metrics)
                HorizontalDivider(color = OutlineVariant)
                SettingsSimklStorageHeaderRow(totalBytes = metrics.simklTotalBytes)
                SettingsStorageDetailRow(
                    label = "Image cache:",
                    sizeBytes = metrics.imageCache.sizeBytes,
                    itemCount = metrics.imageCache.itemCount,
                    color = ImageCacheBlue
                )
                SettingsStorageDetailRow(
                    label = "Media Item cache:",
                    sizeBytes = metrics.mediaItemCache.sizeBytes,
                    itemCount = metrics.mediaItemCache.itemCount,
                    color = PurpleLight,
                    isEstimated = true
                )
                SettingsStorageDetailRow(
                    label = "Downloads:",
                    sizeBytes = metrics.downloads.sizeBytes,
                    itemCount = metrics.downloads.itemCount,
                    color = GreenSuccess
                )
                if (metrics.hasInProgress) {
                    SettingsInProgressStorageDetailRow(
                        inProgressDownloads = metrics.inProgressDownloads,
                        pendingDownloadsSizeBytes = metrics.pendingDownloadsSizeBytes,
                        color = InProgressOrange
                    )
                }
                SettingsClearCacheButtonRow(onOpenClearDialog = onOpenClearDialog)
            }
        }
    }
}

@Composable
private fun SettingsStorageProgressBarSkeleton(skeletonColor: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(CircleShape)
            .background(skeletonColor)
    )
}

@Composable
private fun SettingsStorageSubLabelsSkeleton(skeletonColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(120.dp)
                .height(12.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(skeletonColor)
        )
        Box(
            modifier = Modifier
                .width(60.dp)
                .height(12.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(skeletonColor)
        )
    }
}

@Composable
private fun SettingsSimklHeaderSkeleton(skeletonColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .width(150.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(skeletonColor)
        )
        Box(
            modifier = Modifier
                .width(80.dp)
                .height(12.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(skeletonColor)
        )
    }
}

@Composable
private fun SettingsStorageDetailRowSkeleton(skeletonColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(skeletonColor)
            )
            Box(
                modifier = Modifier
                    .width(100.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(skeletonColor)
            )
        }
        Box(
            modifier = Modifier
                .width(90.dp)
                .height(12.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(skeletonColor)
        )
    }
}

@Composable
private fun SettingsStorageButtonSkeleton(skeletonColor: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(skeletonColor)
    )
}

@Composable
private fun SettingsStorageSkeletonContent() {
    val transition = rememberInfiniteTransition(label = "skeleton_shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    val skeletonColor = OutlineVariant.copy(alpha = alpha)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettingsStorageProgressBarSkeleton(skeletonColor = skeletonColor)
        SettingsStorageSubLabelsSkeleton(skeletonColor = skeletonColor)
        HorizontalDivider(color = OutlineVariant)
        SettingsSimklHeaderSkeleton(skeletonColor = skeletonColor)
        SettingsStorageDetailRowSkeleton(skeletonColor = skeletonColor)
        SettingsStorageDetailRowSkeleton(skeletonColor = skeletonColor)
        SettingsStorageDetailRowSkeleton(skeletonColor = skeletonColor)
        SettingsStorageButtonSkeleton(skeletonColor = skeletonColor)
    }
}

@Composable
private fun SettingsDeviceStorageHeaderRow(
    isNearRetainSpace: Boolean,
    onOpenWarningDialog: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Device storage",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )
        if (isNearRetainSpace) {
            IconButton(
                onClick = onOpenWarningDialog,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = EmergencyHome,
                    contentDescription = "Storage warning",
                    tint = YellowWarning
                )
            }
        }
    }
}

private data class StorageSegment(
    val fraction: Float,
    val sizeBytes: Long,
    val color: Color
)

@Composable
private fun SettingsStorageSegmentedProgressBar(
    metrics: StorageCategoryMetrics
) {
    val total = metrics.totalDeviceBytes.coerceAtLeast(1L).toFloat()
    val targetOtherFraction = (metrics.otherUsedBytes / total).coerceIn(0f, 1f)
    val targetImageFraction = (metrics.imageCache.sizeBytes / total).coerceIn(0f, 1f)
    val targetMediaItemFraction = (metrics.mediaItemCache.sizeBytes / total).coerceIn(0f, 1f)
    val targetDownloadsFraction = (metrics.downloads.sizeBytes / total).coerceIn(0f, 1f)
    val targetPendingFraction = (metrics.pendingDownloadsSizeBytes / total).coerceIn(0f, 1f)
    val targetDownloadedFraction = (metrics.inProgressDownloads.downloadedBytes / total).coerceIn(0f, targetPendingFraction)

    val animSpec = tween<Float>(durationMillis = 600, easing = FastOutSlowInEasing)
    val otherFraction by animateFloatAsState(targetValue = targetOtherFraction, animationSpec = animSpec, label = "other_fraction")
    val imageFraction by animateFloatAsState(targetValue = targetImageFraction, animationSpec = animSpec, label = "image_fraction")
    val mediaItemFraction by animateFloatAsState(targetValue = targetMediaItemFraction, animationSpec = animSpec, label = "media_item_fraction")
    val downloadsFraction by animateFloatAsState(targetValue = targetDownloadsFraction, animationSpec = animSpec, label = "downloads_fraction")
    val pendingFraction by animateFloatAsState(targetValue = targetPendingFraction, animationSpec = animSpec, label = "pending_fraction")
    val downloadedFraction by animateFloatAsState(targetValue = targetDownloadedFraction, animationSpec = animSpec, label = "downloaded_fraction")

    val stripeTransition = rememberInfiniteTransition(label = "stripe_transition")
    val stripeProgress by stripeTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "stripe_progress"
    )

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(CircleShape)
    ) {
        val width = size.width
        val height = size.height

        // Background track (free space)
        drawRect(color = OutlineVariant.copy(alpha = 0.3f), size = size)

        val totalUsedFraction = (otherFraction + imageFraction + mediaItemFraction + downloadsFraction + pendingFraction).coerceIn(0f, 1f)
        val totalUsedWidth = width * totalUsedFraction

        if (totalUsedWidth > 0f) {
            val filledPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(0f, 0f, totalUsedWidth, height),
                        cornerRadius = CornerRadius(height / 2f, height / 2f)
                    )
                )
            }
            clipPath(filledPath) {
                var startX = 0f
                val minSegmentWidth = 2.dp.toPx()

                val solidSegments = listOf(
                    StorageSegment(otherFraction, metrics.otherUsedBytes, OutlineGrey),
                    StorageSegment(imageFraction, metrics.imageCache.sizeBytes, ImageCacheBlue),
                    StorageSegment(mediaItemFraction, metrics.mediaItemCache.sizeBytes, PurpleLight),
                    StorageSegment(downloadsFraction, metrics.downloads.sizeBytes, GreenSuccess)
                )

                for (segment in solidSegments) {
                    if (segment.sizeBytes > 0L) {
                        val calculatedWidth = width * segment.fraction
                        val segWidth = calculatedWidth.coerceAtLeast(minSegmentWidth)
                        val drawWidth = segWidth.coerceAtMost(width - startX)
                        if (drawWidth > 0f) {
                            drawRect(
                                color = segment.color,
                                topLeft = Offset(startX, 0f),
                                size = Size(drawWidth, height)
                            )
                            startX += drawWidth
                        }
                    }
                }

                if (metrics.pendingDownloadsSizeBytes > 0L) {
                    val calculatedPendingWidth = width * pendingFraction
                    val pendingSegWidth = calculatedPendingWidth.coerceAtLeast(minSegmentWidth)
                    val drawPendingWidth = pendingSegWidth.coerceAtMost(width - startX)

                    if (drawPendingWidth > 0f) {
                        drawRect(
                            color = InProgressOrange.copy(alpha = 0.3f),
                            topLeft = Offset(startX, 0f),
                            size = Size(drawPendingWidth, height)
                        )

                        if (metrics.inProgressDownloads.downloadedBytes > 0L) {
                            val calculatedDownloadedWidth = width * downloadedFraction
                            val drawDownloadedWidth = calculatedDownloadedWidth.coerceAtMost(drawPendingWidth)

                            if (drawDownloadedWidth > 0f) {
                                drawRect(
                                    color = InProgressOrange,
                                    topLeft = Offset(startX, 0f),
                                    size = Size(drawDownloadedWidth, height)
                                )

                                clipRect(
                                    left = startX,
                                    top = 0f,
                                    right = startX + drawDownloadedWidth,
                                    bottom = height
                                ) {
                                    val stripeColor = Color.White.copy(alpha = 0.7f)
                                    val stripeWidth = 2.dp.toPx()
                                    val stripeSpacing = 5.dp.toPx()
                                    val stripeOffset = stripeProgress * stripeSpacing
                                    var x = -height + stripeOffset
                                    while (x < drawDownloadedWidth + height) {
                                        drawLine(
                                            color = stripeColor,
                                            start = Offset(startX + x, height),
                                            end = Offset(startX + x + height, 0f),
                                            strokeWidth = stripeWidth
                                        )
                                        x += stripeSpacing
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsStorageUsageSubLabels(
    metrics: StorageCategoryMetrics
) {
    val usedBytes = (metrics.totalDeviceBytes - metrics.freeDeviceBytes).coerceAtLeast(0L)
    val usedText = "${usedBytes.formatBytes()} of ${metrics.totalDeviceBytes.formatBytes()} used"
    val freeText = "${metrics.freeDeviceBytes.formatBytes()} free"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = usedText, fontSize = 12.sp, color = TextSubtle)
        Text(text = freeText, fontSize = 12.sp, color = TextSubtle)
    }
}

@Composable
private fun SettingsSimklStorageHeaderRow(
    totalBytes: Long
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Used by Simkl-Calendar",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary
        )
        Text(
            text = "Total: ~${totalBytes.formatBytes()}",
            fontSize = 12.sp,
            color = TextSubtle
        )
    }
}

@Composable
private fun SettingsStorageDetailRow(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    trailingContent: @Composable () -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(modifier = Modifier.size(8.dp)) {
                drawCircle(color = color)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = label, fontSize = 13.sp, color = TextPrimary)
        }
        trailingContent()
    }
}

@Composable
private fun SettingsStorageDetailRow(
    label: String,
    sizeBytes: Long,
    itemCount: Int,
    color: Color,
    modifier: Modifier = Modifier,
    isEstimated: Boolean = false
) {
    SettingsStorageDetailRow(
        label = label,
        color = color,
        modifier = modifier
    ) {
        val formattedSize = if (isEstimated) "~${sizeBytes.formatBytes()}" else sizeBytes.formatBytes()
        Text(
            text = "$formattedSize • $itemCount items",
            fontSize = 13.sp,
            color = TextSubtle
        )
    }
}

@Composable
private fun SettingsInProgressStorageDetailRow(
    inProgressDownloads: InProgressDownloadsMetrics,
    pendingDownloadsSizeBytes: Long,
    color: Color,
    modifier: Modifier = Modifier
) {
    val isSmallScreen = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp() < 600.dp
    }

    SettingsStorageDetailRow(
        label = if (isSmallScreen) "In Progress:" else "In-progress downloads:",
        color = color,
        modifier = modifier
    ) {
        val parts = mutableListOf<String>()

        if (inProgressDownloads.downloadSpeed > 0L) {
            val speedStr = "${inProgressDownloads.downloadSpeed.formatBytes()}/s"
            val etaStr = if (inProgressDownloads.remainingSizeBytes > 0L) {
                val remainingSeconds = (inProgressDownloads.remainingSizeBytes / inProgressDownloads.downloadSpeed.toDouble()).toLong()
                DateUtil.formatDuration(remainingSeconds)
            } else null
            val speedEtaText = if (etaStr != null) "$speedStr (ETA: $etaStr)" else speedStr
            parts.add(speedEtaText)
        }

        val downloadedStr = inProgressDownloads.downloadedBytes.formatBytes()
        val totalSizeStr = pendingDownloadsSizeBytes.formatBytes()
        parts.add("$downloadedStr / $totalSizeStr")
        parts.add("${inProgressDownloads.itemCount} / ${inProgressDownloads.totalItemCount} items")

        Text(
            text = parts.joinToString(" • "),
            fontSize = 13.sp,
            color = TextSubtle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsClearCacheButtonRow(
    onOpenClearDialog: () -> Unit
) {
    OutlinedButton(
        onClick = onOpenClearDialog,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Default.Delete,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text("Clear Cache")
    }
}

@Composable
private fun SettingsStorageConfigCard(
    storagePrefs: StoragePreferences,
    onUpdateRetainSpace: (Double, SizeUnit) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
        border = BorderStroke(1.dp, OutlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Storage Configuration",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            DataSizeInputRow(
                label = "Retain free space",
                subtitle = "Minimum free storage to retain on device. Torrent searches and downloads are paused below this threshold.",
                value = storagePrefs.retainFreeSpaceValue,
                unit = storagePrefs.retainFreeSpaceUnit,
                onValueUnitChange = onUpdateRetainSpace,
                enabled = true
            )
        }
    }
}

@Composable
fun SettingsClearCacheDialog(
    onDismiss: () -> Unit,
    onClearImageCache: () -> Unit,
    onClearMediaItemCache: () -> Unit,
    onClearAll: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clear Cache") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select which cache you would like to clear:", fontSize = 14.sp)
                OutlinedButton(
                    onClick = onClearImageCache,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Clear Image Cache")
                }
                OutlinedButton(
                    onClick = onClearMediaItemCache,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Clear Media Item Cache")
                }
                Button(
                    onClick = onClearAll,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Clear All")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SettingsStorageWarningDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = EmergencyHome,
                contentDescription = null,
                tint = YellowWarning,
                modifier = Modifier.size(32.dp)
            )
        },
        title = { Text("Storage Space Warning") },
        text = {
            Text(
                "Available device free space (accounting for in-progress downloads) is near or below your configured retain limit. " +
                "Automatic downloads that would drop free space below this limit will be skipped to prevent running out of storage.",
                fontSize = 14.sp
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("OK")
            }
        }
    )
}
