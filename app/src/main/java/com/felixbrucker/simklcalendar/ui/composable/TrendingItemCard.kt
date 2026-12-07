package com.felixbrucker.simklcalendar.ui.composable

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.felixbrucker.simklcalendar.data.database.entities.TrendingMediaItem
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.model.WatchlistStatus

@Composable
fun TrendingItemCard(
    trendingItem: TrendingMediaItem,
    watchlistStatus: WatchlistStatus?,
    onItemClick: (Int, MediaType) -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    MediaItemCard(
        simklId = trendingItem.trendingEntry.simklId,
        mediaType = trendingItem.trendingEntry.mediaType,
        itemWithDetails = trendingItem.mediaItem,
        watchlistStatus = watchlistStatus,
        onItemClick = onItemClick,
        modifier = modifier,
        rank = trendingItem.trendingEntry.rank,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope
    )
}
