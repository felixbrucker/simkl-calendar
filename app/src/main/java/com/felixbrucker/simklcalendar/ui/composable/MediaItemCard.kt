package com.felixbrucker.simklcalendar.ui.composable

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.felixbrucker.simklcalendar.data.database.entities.MediaItemWithDetails
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.model.WatchlistStatus
import com.felixbrucker.simklcalendar.data.util.MediaFormatter
import com.felixbrucker.simklcalendar.data.util.displayTitle
import com.felixbrucker.simklcalendar.ui.theme.*
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun SwipeToIgnoreContainer(
    simklId: Int,
    isIgnored: Boolean,
    includeIgnored: Boolean,
    onToggleIgnore: (Int, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    // Avoid rememberSaveable so LazyColumn does not restore a dismissed state and auto-unignore on reappearance.
    val dismissState = remember(simklId, density) {
        SwipeToDismissBoxState(
            initialValue = SwipeToDismissBoxValue.Settled,
            positionalThreshold = { with(density) { 56.dp.toPx() } }
        )
    }
    val coroutineScope = rememberCoroutineScope()
    val currentIsIgnored by rememberUpdatedState(isIgnored)
    val currentIncludeIgnored by rememberUpdatedState(includeIgnored)
    val currentOnToggleIgnore by rememberUpdatedState(onToggleIgnore)
    val onDismiss = remember(simklId, dismissState) {
        { _: SwipeToDismissBoxValue ->
            currentOnToggleIgnore(simklId, currentIsIgnored)
            if (currentIncludeIgnored) {
                coroutineScope.launch { dismissState.reset() }
            }
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            SwipeToIgnoreBackground(
                dismissDirection = dismissState.dismissDirection,
                offsetProvider = { runCatching { dismissState.requireOffset() }.getOrDefault(0f) },
                isIgnored = isIgnored
            )
        },
        onDismiss = onDismiss,
        modifier = modifier
    ) {
        content()
    }
}

@Composable
private fun SwipeToIgnoreBackground(
    dismissDirection: SwipeToDismissBoxValue,
    offsetProvider: () -> Float,
    isIgnored: Boolean
) {
    if (dismissDirection == SwipeToDismissBoxValue.Settled) return
    val alignment = if (dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
        Alignment.CenterStart
    } else {
        Alignment.CenterEnd
    }
    val containerColor = if (isIgnored) SurfaceGreen else SurfaceRedDeep
    val tintColor = if (isIgnored) GreenSuccess else ErrorPink
    val icon = if (isIgnored) Icons.Default.Visibility else Icons.Default.VisibilityOff
    val label = if (isIgnored) "Unignore" else "Ignore"

    val cardPath = remember { Path() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithContent {
                val offset = offsetProvider()
                if (offset != 0f) {
                    val horizontalPaddingPx = 16.dp.toPx()
                    val verticalPaddingPx = 6.dp.toPx()
                    val cornerRadiusPx = 12.dp.toPx()
                    cardPath.rewind()
                    cardPath.addRoundRect(
                        RoundRect(
                            left = horizontalPaddingPx + offset,
                            top = verticalPaddingPx,
                            right = size.width - horizontalPaddingPx + offset,
                            bottom = size.height - verticalPaddingPx,
                            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
                        )
                    )
                    clipPath(path = cardPath, clipOp = ClipOp.Difference) {
                        this@drawWithContent.drawContent()
                    }
                }
            }
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .padding(horizontal = 20.dp),
        contentAlignment = alignment
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tintColor)
            Text(text = label, color = tintColor, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

@Composable
fun MediaItemCard(
    simklId: Int,
    mediaType: MediaType,
    itemWithDetails: MediaItemWithDetails?,
    watchlistStatus: WatchlistStatus?,
    onItemClick: (Int, MediaType) -> Unit,
    modifier: Modifier = Modifier,
    rank: Int? = null,
    isIgnored: Boolean = false,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val mediaItem = itemWithDetails?.mediaItem

    val density = LocalDensity.current
    val isTablet = with(density) { LocalWindowInfo.current.containerSize.width.toDp() >= 600.dp }
    val containerColor = if (isIgnored) SurfaceRedDark.copy(alpha = 0.3f) else SurfaceContainer
    val borderColor = if (isIgnored) ErrorPink.copy(alpha = 0.5f) else OutlineVariant

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .sharedBoundsItem(
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
                key = "container_$simklId"
            )
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable { onItemClick(simklId, mediaType) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (isIgnored) 0.65f else 1f)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Big centered ranking number in front of the poster (for tablet layout when rank is present)
            if (isTablet && rank != null) {
                Box(
                    modifier = Modifier.size(width = 40.dp, height = 130.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$rank",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = PurpleLight
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))
            }

            // Unified Poster Column: Image Top + Bottom Media Type Banner extending poster
            Column(
                modifier = Modifier
                    .sharedBoundsItem(
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        key = "poster_$simklId"
                    )
                    .width(75.dp)
                    .clip(RoundedCornerShape(8.dp)),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                WatchlistOverlayPosterWithBadge(
                    posterFragment = mediaItem?.poster,
                    contentDescription = "${mediaItem?.title ?: "Media"} Poster",
                    mediaType = mediaType,
                    watchlistStatus = watchlistStatus,
                    modifier = Modifier.width(75.dp),
                    posterHeight = 110.dp,
                    iconSize = 24.dp
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                MediaItemTitleRow(
                    simklId = simklId,
                    title = mediaItem?.displayTitle ?: mediaItem?.title ?: "Loading...",
                    isIgnored = isIgnored,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope
                )

                if (!mediaItem?.titleRomaji.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = mediaItem.titleRomaji,
                        fontSize = 13.sp,
                        color = TextSubtle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Subtitle string
                if (mediaItem != null) {
                    val subtitle = remember(mediaItem) {
                        MediaFormatter.formatMediaSubtitle(mediaItem)
                    }
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            color = TextSubtle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Genres
                val genres = itemWithDetails?.genres
                if (!genres.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = genres.joinToString(" • "),
                        fontSize = 10.sp,
                        color = PurpleLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Summary / Description (ellipsed)
                if (!mediaItem?.description.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = mediaItem.description,
                        fontSize = 12.sp,
                        color = TextGrey,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Footer with Rating
                if (mediaItem?.rating != null && mediaItem.rating > 0f) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = YellowAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f", mediaItem.rating),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaItemTitleRow(
    simklId: Int,
    title: String,
    isIgnored: Boolean,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .sharedElementItem(
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    key = "title_$simklId"
                )
        )
        if (isIgnored) {
            IgnoredMediaBadge()
        }
    }
}

@Composable
private fun IgnoredMediaBadge() {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(SurfaceRedDeep)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Default.VisibilityOff,
            contentDescription = "Ignored",
            tint = ErrorPink,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = "IGNORED",
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = ErrorPink,
            lineHeight = 9.sp
        )
    }
}

@Composable
fun MediaItemSkeletonCard(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "media_skeleton_shimmer")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "media_skeleton_alpha"
    )
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
        border = BorderStroke(1.dp, OutlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        MediaItemSkeletonRow(alpha = alpha)
    }
}

@Composable
private fun MediaItemSkeletonRow(alpha: Float) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(75.dp)
                .height(110.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(OutlineVariant.copy(alpha = alpha))
        )
        Spacer(modifier = Modifier.width(16.dp))
        MediaItemSkeletonDetails(alpha = alpha, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun MediaItemSkeletonDetails(
    alpha: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.65f)
                .height(18.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(OutlineVariant.copy(alpha = alpha))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .height(12.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(OutlineVariant.copy(alpha = alpha))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .height(28.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(OutlineVariant.copy(alpha = alpha))
        )
    }
}
