package com.felixbrucker.simklcalendar.ui.composable

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.felixbrucker.simklcalendar.ui.theme.SurfaceDark
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun FilterSidebarLayout(
    isFilterOpen: Boolean,
    onDismissFilter: () -> Unit,
    sidebarContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    sidebarWidth: Dp = 320.dp,
    mainContent: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = modifier) {
        val isTablet = maxWidth >= 600.dp

        if (isFilterOpen && !isTablet) {
            BackHandler(enabled = true, onBack = onDismissFilter)
        }

        if (isTablet) {
            FilterTabletLayout(
                isFilterOpen = isFilterOpen,
                sidebarWidth = sidebarWidth,
                sidebarContent = sidebarContent,
                mainContent = mainContent
            )
        } else {
            FilterMobileLayout(
                isFilterOpen = isFilterOpen,
                sidebarWidth = sidebarWidth,
                onDismissFilter = onDismissFilter,
                sidebarContent = sidebarContent,
                mainContent = mainContent
            )
        }
    }
}

@Composable
private fun FilterTabletLayout(
    isFilterOpen: Boolean,
    sidebarWidth: Dp,
    sidebarContent: @Composable () -> Unit,
    mainContent: @Composable () -> Unit
) {
    Row(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            mainContent()
        }

        AnimatedVisibility(
            visible = isFilterOpen,
            enter = expandHorizontally(expandFrom = Alignment.End, animationSpec = tween(250)) +
                    slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(250)) +
                    fadeIn(animationSpec = tween(200)),
            exit = shrinkHorizontally(shrinkTowards = Alignment.End, animationSpec = tween(200)) +
                    slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(200)) +
                    fadeOut(animationSpec = tween(200))
        ) {
            Box(
                modifier = Modifier
                    .width(sidebarWidth)
                    .fillMaxHeight()
                    .background(SurfaceDark)
                    .padding(start = 8.dp, end = 16.dp, bottom = 16.dp, top = 8.dp)
            ) {
                sidebarContent()
            }
        }
    }
}

@Composable
private fun FilterMobileLayout(
    isFilterOpen: Boolean,
    sidebarWidth: Dp,
    onDismissFilter: () -> Unit,
    sidebarContent: @Composable () -> Unit,
    mainContent: @Composable () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        mainContent()

        FilterMobileFilterOverlay(
            isFilterOpen = isFilterOpen,
            sidebarWidth = sidebarWidth,
            onDismissFilter = onDismissFilter,
            sidebarContent = sidebarContent
        )
    }
}

@Composable
private fun FilterMobileFilterOverlay(
    isFilterOpen: Boolean,
    sidebarWidth: Dp,
    onDismissFilter: () -> Unit,
    sidebarContent: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val sidebarWidthPx = with(density) { sidebarWidth.toPx() }
    val offsetX = remember { Animatable(sidebarWidthPx) }

    LaunchedEffect(isFilterOpen) {
        if (isFilterOpen) {
            offsetX.animateTo(0f, animationSpec = tween(250))
        } else {
            offsetX.animateTo(sidebarWidthPx, animationSpec = tween(200))
        }
    }

    if (isFilterOpen || offsetX.value < sidebarWidthPx) {
        val alpha = (1f - (offsetX.value / sidebarWidthPx)).coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f * alpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissFilter
                ),
            contentAlignment = Alignment.CenterEnd
        ) {
            FilterMobileFilterSidebar(
                sidebarWidth = sidebarWidth,
                offsetX = offsetX,
                onDismissFilter = onDismissFilter,
                sidebarContent = sidebarContent
            )
        }
    }
}

@Composable
private fun FilterMobileFilterSidebar(
    sidebarWidth: Dp,
    offsetX: Animatable<Float, AnimationVector1D>,
    onDismissFilter: () -> Unit,
    sidebarContent: @Composable () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val sidebarWidthPx = with(density) { sidebarWidth.toPx() }
    val viewConfiguration = LocalViewConfiguration.current

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(sidebarWidth)
            .offset { IntOffset(offsetX.value.roundToInt(), 0) }
            .background(SurfaceDark)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .swipeToDismissSidebar(
                offsetX = offsetX,
                sidebarWidthPx = sidebarWidthPx,
                touchSlop = viewConfiguration.touchSlop,
                coroutineScope = coroutineScope,
                onDismissFilter = onDismissFilter
            )
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 8.dp)
    ) {
        sidebarContent()
    }
}

private fun Modifier.swipeToDismissSidebar(
    offsetX: Animatable<Float, AnimationVector1D>,
    sidebarWidthPx: Float,
    touchSlop: Float,
    coroutineScope: CoroutineScope,
    onDismissFilter: () -> Unit
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(pass = PointerEventPass.Initial, requireUnconsumed = false)
        val velocityTracker = VelocityTracker()
        velocityTracker.addPosition(down.uptimeMillis, down.position)
        val pointerId = down.id

        var totalDx = 0f
        var totalDy = 0f
        var isHorizontalDrag = false

        while (true) {
            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
            if (!change.pressed) break

            val currentPos = change.position
            val prevPos = change.previousPosition
            val dx = currentPos.x - prevPos.x
            val dy = currentPos.y - prevPos.y
            totalDx += dx
            totalDy += dy

            if (!isHorizontalDrag) {
                if (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop) {
                    if (abs(totalDx) > abs(totalDy) && totalDx > 0f) {
                        isHorizontalDrag = true
                    } else {
                        break
                    }
                }
            }

            if (isHorizontalDrag) {
                velocityTracker.addPosition(change.uptimeMillis, change.position)
                change.consume()
                coroutineScope.launch {
                    val newOffset = (offsetX.value + dx).coerceIn(0f, sidebarWidthPx)
                    offsetX.snapTo(newOffset)
                }
            }
        }

        if (isHorizontalDrag) {
            val velocity = velocityTracker.calculateVelocity().x
            coroutineScope.launch {
                if (offsetX.value >= sidebarWidthPx * 0.4f || velocity > 600f) {
                    offsetX.animateTo(sidebarWidthPx, animationSpec = tween(200))
                    onDismissFilter()
                } else {
                    offsetX.animateTo(0f, animationSpec = tween(200))
                }
            }
        }
    }
}
