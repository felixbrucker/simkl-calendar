package com.felixbrucker.simklcalendar.ui.composable

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

data class StatusSlotItem(
    val key: String,
    val content: @Composable () -> Unit,
)

@Composable
fun TopAppBarStatusSlot(
    items: List<StatusSlotItem>,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
) {
    StatusSlotContentSwitcher(
        activeStack = items,
        visible = visible,
        modifier = modifier,
    )
}

@Composable
private fun StatusSlotContentSwitcher(
    activeStack: List<StatusSlotItem>,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    val currentTopItem = if (visible) activeStack.lastOrNull() else null
    val effectiveSize = if (visible) activeStack.size else 0

    var previousSize by remember { mutableIntStateOf(0) }
    val isPushDirection = effectiveSize >= previousSize

    if (effectiveSize != previousSize) {
        previousSize = effectiveSize
    }

    val contentTransition = updateTransition(
        targetState = currentTopItem,
        label = "status_slot_stack_transition",
    )

    contentTransition.AnimatedContent(
        modifier = modifier,
        contentAlignment = Alignment.Center,
        contentKey = { it?.key },
        transitionSpec = { createStackTransitionSpec(isPush = isPushDirection) },
    ) { targetItem ->
        targetItem?.content?.invoke()
    }
}

private fun createStackTransitionSpec(isPush: Boolean): ContentTransform =
    if (isPush) {
        ContentTransform(
            targetContentEnter = slideInVertically(
                initialOffsetY = { -it },
                animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
            ) + fadeIn(animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing)),
            initialContentExit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
            ) + fadeOut(animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing)),
            sizeTransform = SizeTransform(clip = false),
        )
    } else {
        ContentTransform(
            targetContentEnter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
            ) + fadeIn(animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing)),
            initialContentExit = slideOutVertically(
                targetOffsetY = { -it },
                animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
            ) + fadeOut(animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing)),
            sizeTransform = SizeTransform(clip = false),
        )
    }
