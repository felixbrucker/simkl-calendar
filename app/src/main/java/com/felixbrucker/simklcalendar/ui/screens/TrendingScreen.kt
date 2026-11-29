package com.felixbrucker.simklcalendar.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.CoroutineScope
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import com.felixbrucker.simklcalendar.ui.composable.VerticalScrollbar
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.pointerInput
import com.felixbrucker.simklcalendar.data.database.entities.TrendingMediaItem
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.model.TrendingPeriod
import com.felixbrucker.simklcalendar.data.model.WatchlistStatus
import com.felixbrucker.simklcalendar.data.preferences.UiPreferences
import com.felixbrucker.simklcalendar.ui.composable.MediaTypeFilterChips
import com.felixbrucker.simklcalendar.ui.composable.SearchBarDisplayMode
import com.felixbrucker.simklcalendar.ui.composable.TopAppBarTitleSectionWithExpandableSearch
import com.felixbrucker.simklcalendar.ui.composable.TrendingItemCard
import com.felixbrucker.simklcalendar.ui.composable.TrendingPeriodSelector
import com.felixbrucker.simklcalendar.ui.theme.*
import com.felixbrucker.simklcalendar.ui.viewmodel.MediaItemHolder
import com.felixbrucker.simklcalendar.ui.viewmodel.TrendingViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun TrendingScreen(
    viewModel: TrendingViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (Int, MediaType) -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val trendingItems by viewModel.trendingMediaItems.collectAsState()
    val watchlistStatusMap by viewModel.watchlistStatusMap.collectAsState()
    val uiPreferences by viewModel.uiPreferences.collectAsState()
    val trendingPeriod by viewModel.trendingPeriod.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val minYearBound by viewModel.minTrendingYear.collectAsState()
    val maxYearBound by viewModel.maxTrendingYear.collectAsState()

    var isSearchActive by remember { mutableStateOf(false) }
    var isSearchFocused by remember { mutableStateOf(false) }
    val isFilterSidebarOpen = uiPreferences.trendingFilterSidebarVisible
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()

    val isImeVisible = WindowInsets.isImeVisible
    LaunchedEffect(isImeVisible) {
        if (!isImeVisible && isSearchFocused) {
            focusManager.clearFocus()
            isSearchFocused = false
            if (searchQuery.isBlank()) isSearchActive = false
        }
    }

    val searchDisplayMode = when {
        isSearchActive || isSearchFocused -> SearchBarDisplayMode.EXPANDED
        else -> SearchBarDisplayMode.HIDDEN
    }

    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    val screenWidthDp = with(density) { windowInfo.containerSize.width.toDp() }
    val isTablet = screenWidthDp >= 600.dp

    BackHandler(enabled = isSearchActive || searchQuery.isNotBlank() || (isFilterSidebarOpen && !isTablet)) {
        if (isFilterSidebarOpen && !isTablet) {
            viewModel.toggleTrendingFilterSidebarVisible()
        } else if (searchQuery.isNotBlank()) {
            viewModel.clearSearchQuery()
        }
        isSearchActive = false
        isSearchFocused = false
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    val listState = rememberLazyListState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    TopAppBarTitleSectionWithExpandableSearch(
                        searchDisplayMode = searchDisplayMode,
                        searchQuery = searchQuery,
                        searchQueryPlaceholder = "Search trending items...",
                        focusRequester = focusRequester,
                        onSearchQueryChange = { viewModel.setSearchQuery(it) },
                        onFocusChanged = { isSearchFocused = it },
                        onSearch = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            isSearchFocused = false
                            if (searchQuery.isBlank()) isSearchActive = false
                        },
                        onClearSearch = {
                            viewModel.clearSearchQuery()
                            isSearchActive = false
                            isSearchFocused = false
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        },
                        regularTopAppBarTitleSection = {
                            Text("Trending (${trendingPeriod.titleLabel})", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    TrendingTopBarActions(
                        searchDisplayMode = searchDisplayMode,
                        isFilterOpen = isFilterSidebarOpen,
                        onOpenSearch = {
                            isSearchActive = true
                            coroutineScope.launch {
                                delay(100.milliseconds)
                                focusRequester.requestFocus()
                                keyboardController?.show()
                            }
                        },
                        onToggleFilters = { viewModel.toggleTrendingFilterSidebarVisible() }
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
            )
        },
        containerColor = SurfaceDark
    ) { innerPadding ->
        TrendingContentHost(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            trendingItems = trendingItems,
            watchlistStatusMap = watchlistStatusMap,
            uiPreferences = uiPreferences,
            isRefreshing = isRefreshing,
            isFilterOpen = isFilterSidebarOpen,
            listState = listState,
            minYearBound = minYearBound,
            maxYearBound = maxYearBound,
            onRefresh = { viewModel.refreshTrending() },
            onDismissFilter = { viewModel.toggleTrendingFilterSidebarVisible() },
            onItemClick = { simklId, mediaType ->
                onNavigateToDetail(simklId, mediaType)
            },
            viewModel = viewModel,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope
        )
    }
}

@Composable
private fun TrendingContentHost(
    modifier: Modifier = Modifier,
    trendingItems: List<TrendingMediaItem>,
    watchlistStatusMap: Map<Int, WatchlistStatus>,
    uiPreferences: UiPreferences,
    isRefreshing: Boolean,
    isFilterOpen: Boolean,
    listState: LazyListState,
    minYearBound: Int,
    maxYearBound: Int,
    onRefresh: () -> Unit,
    onDismissFilter: () -> Unit,
    onItemClick: (Int, MediaType) -> Unit,
    viewModel: TrendingViewModel,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?
) {
    BoxWithConstraints(modifier = modifier) {
        val isTablet = maxWidth >= 600.dp
        if (isTablet) {
            TrendingTabletLayout(
                trendingItems = trendingItems,
                watchlistStatusMap = watchlistStatusMap,
                uiPreferences = uiPreferences,
                isRefreshing = isRefreshing,
                isFilterOpen = isFilterOpen,
                listState = listState,
                minYearBound = minYearBound,
                maxYearBound = maxYearBound,
                onRefresh = onRefresh,
                onItemClick = onItemClick,
                viewModel = viewModel,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope
            )
        } else {
            TrendingMobileLayout(
                trendingItems = trendingItems,
                watchlistStatusMap = watchlistStatusMap,
                uiPreferences = uiPreferences,
                isRefreshing = isRefreshing,
                isFilterOpen = isFilterOpen,
                listState = listState,
                minYearBound = minYearBound,
                maxYearBound = maxYearBound,
                onRefresh = onRefresh,
                onDismissFilter = onDismissFilter,
                onItemClick = onItemClick,
                viewModel = viewModel,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope
            )
        }
    }
}

@Composable
private fun TrendingTabletLayout(
    trendingItems: List<TrendingMediaItem>,
    watchlistStatusMap: Map<Int, WatchlistStatus>,
    uiPreferences: UiPreferences,
    isRefreshing: Boolean,
    isFilterOpen: Boolean,
    listState: LazyListState,
    minYearBound: Int,
    maxYearBound: Int,
    onRefresh: () -> Unit,
    onItemClick: (Int, MediaType) -> Unit,
    viewModel: TrendingViewModel,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?
) {
    Row(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            TrendingMainContent(
                trendingItems = trendingItems,
                watchlistStatusMap = watchlistStatusMap,
                isRefreshing = isRefreshing,
                listState = listState,
                onRefresh = onRefresh,
                onItemClick = onItemClick,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope
            )
        }

        AnimatedVisibility(
            visible = isFilterOpen,
            enter = expandHorizontally(expandFrom = Alignment.End, animationSpec = tween(250)) + slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(250)) + fadeIn(animationSpec = tween(200)),
            exit = shrinkHorizontally(shrinkTowards = Alignment.End, animationSpec = tween(200)) + slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(200)) + fadeOut(animationSpec = tween(200))
        ) {
            Box(
                modifier = Modifier
                    .width(320.dp)
                    .fillMaxHeight()
                    .background(SurfaceDark)
                    .padding(start = 8.dp, end = 16.dp, bottom = 16.dp, top = 8.dp)
            ) {
                TrendingFilterSidebarContent(
                    uiPreferences = uiPreferences,
                    minYearBound = minYearBound,
                    maxYearBound = maxYearBound,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun TrendingMobileLayout(
    trendingItems: List<TrendingMediaItem>,
    watchlistStatusMap: Map<Int, WatchlistStatus>,
    uiPreferences: UiPreferences,
    isRefreshing: Boolean,
    isFilterOpen: Boolean,
    listState: LazyListState,
    minYearBound: Int,
    maxYearBound: Int,
    onRefresh: () -> Unit,
    onDismissFilter: () -> Unit,
    onItemClick: (Int, MediaType) -> Unit,
    viewModel: TrendingViewModel,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?
) {
    Box(modifier = Modifier.fillMaxSize()) {
        TrendingMainContent(
            trendingItems = trendingItems,
            watchlistStatusMap = watchlistStatusMap,
            isRefreshing = isRefreshing,
            listState = listState,
            onRefresh = onRefresh,
            onItemClick = onItemClick,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope
        )

        TrendingMobileFilterOverlay(
            isFilterOpen = isFilterOpen,
            uiPreferences = uiPreferences,
            minYearBound = minYearBound,
            maxYearBound = maxYearBound,
            onDismissFilter = onDismissFilter,
            viewModel = viewModel
        )
    }
}

@Composable
private fun TrendingMobileFilterOverlay(
    isFilterOpen: Boolean,
    uiPreferences: UiPreferences,
    minYearBound: Int,
    maxYearBound: Int,
    onDismissFilter: () -> Unit,
    viewModel: TrendingViewModel
) {
    val density = LocalDensity.current
    val sidebarWidth = 320.dp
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
            TrendingMobileFilterSidebar(
                sidebarWidth = sidebarWidth,
                offsetX = offsetX,
                uiPreferences = uiPreferences,
                minYearBound = minYearBound,
                maxYearBound = maxYearBound,
                onDismissFilter = onDismissFilter,
                viewModel = viewModel
            )
        }
    }
}

@Composable
private fun TrendingMobileFilterSidebar(
    sidebarWidth: Dp,
    offsetX: Animatable<Float, AnimationVector1D>,
    uiPreferences: UiPreferences,
    minYearBound: Int,
    maxYearBound: Int,
    onDismissFilter: () -> Unit,
    viewModel: TrendingViewModel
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
        TrendingFilterSidebarContent(
            uiPreferences = uiPreferences,
            minYearBound = minYearBound,
            maxYearBound = maxYearBound,
            viewModel = viewModel
        )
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

@Composable
private fun TrendingMainContent(
    trendingItems: List<TrendingMediaItem>,
    watchlistStatusMap: Map<Int, WatchlistStatus>,
    isRefreshing: Boolean,
    listState: LazyListState,
    onRefresh: () -> Unit,
    onItemClick: (Int, MediaType) -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?
) {
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp, end = 8.dp)
            ) {
                items(
                    trendingItems,
                    key = { it.trendingEntry.simklId }
                ) { item ->
                    val watchlistStatus = watchlistStatusMap[item.trendingEntry.simklId]
                    TrendingItemCard(
                        trendingItem = item,
                        watchlistStatus = watchlistStatus,
                        onItemClick = { simklId, mediaType ->
                            item.mediaItem?.let { MediaItemHolder.set(it) }
                            onItemClick(simklId, mediaType)
                        },
                        modifier = Modifier.animateItem(),
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope
                    )
                }
            }

            VerticalScrollbar(
                listState = listState,
                considerStickyHeaders = false,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun TrendingFilterSidebarContent(
    uiPreferences: UiPreferences,
    minYearBound: Int,
    maxYearBound: Int,
    viewModel: TrendingViewModel
) {
    val trendingPeriod by viewModel.trendingPeriod.collectAsState()
    val isSyncing by viewModel.isTrendingPeriodSyncing.collectAsState()
    val availableGenres by viewModel.availableGenres.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TrendingFilterRowMediaType(
            uiPreferences = uiPreferences,
            viewModel = viewModel
        )

        TrendingFilterRowTrendingPeriod(
            trendingPeriod = trendingPeriod,
            isSyncing = isSyncing,
            viewModel = viewModel
        )

        TrendingFilterRowExcludeList(
            excludeOnMyLists = uiPreferences.trendingExcludeOnMyLists,
            viewModel = viewModel
        )

        TrendingFilterRowHasDvd(
            hasDvd = uiPreferences.trendingHasDvd,
            viewModel = viewModel
        )

        TrendingFilterRowMinRating(
            minRating = uiPreferences.trendingMinRating,
            viewModel = viewModel
        )

        TrendingFilterRowMinYear(
            minYear = uiPreferences.trendingMinYear,
            minYearBound = minYearBound,
            maxYearBound = maxYearBound,
            viewModel = viewModel
        )

        TrendingFilterRowGenres(
            availableGenres = availableGenres,
            includedGenres = uiPreferences.trendingIncludedGenres,
            excludedGenres = uiPreferences.trendingExcludedGenres,
            onCycleGenre = { viewModel.cycleGenreFilter(it) }
        )
    }
}

@Composable
private fun TrendingFilterRowGenres(
    availableGenres: List<String>,
    includedGenres: Set<String>,
    excludedGenres: Set<String>,
    onCycleGenre: (String) -> Unit
) {
    if (availableGenres.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Genres",
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        val rows = remember(availableGenres) { availableGenres.chunked(2) }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            rows.forEach { pair ->
                GenreRow(
                    pair = pair,
                    includedGenres = includedGenres,
                    excludedGenres = excludedGenres,
                    onCycleGenre = onCycleGenre
                )
            }
        }
    }
}

@Composable
private fun GenreRow(
    pair: List<String>,
    includedGenres: Set<String>,
    excludedGenres: Set<String>,
    onCycleGenre: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        pair.forEach { genre ->
            val state = when (genre) {
                in includedGenres -> ToggleableState.On
                in excludedGenres -> ToggleableState.Indeterminate
                else -> ToggleableState.Off
            }
            GenreFilterItem(
                genre = genre,
                state = state,
                onToggle = { onCycleGenre(genre) },
                modifier = Modifier.weight(1f)
            )
        }
        if (pair.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun GenreFilterItem(
    genre: String,
    state: ToggleableState,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val checkboxColors = when (state) {
        ToggleableState.On -> CheckboxDefaults.colors(checkedColor = PurpleLight, checkmarkColor = Color.Black)
        ToggleableState.Indeterminate -> CheckboxDefaults.colors(checkedColor = ErrorRed, checkmarkColor = Color.White)
        ToggleableState.Off -> CheckboxDefaults.colors(uncheckedColor = TextGrey)
    }
    Row(
        modifier = modifier
            .clickable(onClick = onToggle)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TriStateCheckbox(
            state = state,
            onClick = onToggle,
            colors = checkboxColors
        )
        Text(
            text = genre,
            color = when (state) {
                ToggleableState.On -> PurpleLight
                ToggleableState.Indeterminate -> ErrorPink
                ToggleableState.Off -> TextPrimary
            },
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TrendingFilterRowMediaType(
    uiPreferences: UiPreferences,
    viewModel: TrendingViewModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MediaTypeFilterChips(
            showTv = uiPreferences.trendingShowTv,
            showAnime = uiPreferences.trendingShowAnime,
            showMovies = uiPreferences.trendingShowMovies,
            onToggleShowTv = { viewModel.toggleShowTv() },
            onToggleShowAnime = { viewModel.toggleShowAnime() },
            onToggleShowMovies = { viewModel.toggleShowMovies() }
        )
    }
}

@Composable
private fun TrendingFilterRowTrendingPeriod(
    trendingPeriod: TrendingPeriod,
    isSyncing: Boolean,
    viewModel: TrendingViewModel
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Period", color = TextPrimary, fontSize = 14.sp)
        TrendingPeriodSelector(
            trendingPeriod = trendingPeriod,
            isSyncing = isSyncing,
            onPeriodSelected = { viewModel.updateTrendingPeriod(it) }
        )
    }
}

@Composable
private fun TrendingFilterRowExcludeList(
    excludeOnMyLists: Boolean,
    viewModel: TrendingViewModel
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = { viewModel.toggleExcludeOnMyLists() }),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Exclude items on my lists", color = TextPrimary, fontSize = 14.sp)
        Checkbox(
            checked = excludeOnMyLists,
            onCheckedChange = { viewModel.toggleExcludeOnMyLists() }
        )
    }
}

@Composable
private fun TrendingFilterRowMinRating(
    minRating: Float,
    viewModel: TrendingViewModel
) {
    var sliderValue by remember(minRating) { mutableFloatStateOf(minRating) }
    val minRatingSliderState = key(minRating) {
        rememberSliderState(
            value = sliderValue,
            steps = 19,
            trackRange = 0f..10f
        )
    }
    minRatingSliderState.value = sliderValue

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Minimum Rating", color = TextPrimary, fontSize = 14.sp)
            Text(
                text = if (sliderValue <= 0f) "Any" else String.format(LocalLocale.current.platformLocale, "%.1f", sliderValue),
                color = PurpleLight,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            state = minRatingSliderState,
            onValueChange = { sliderValue = it },
            onValueChangeFinished = { viewModel.setTrendingMinRating(sliderValue) },
            colors = SliderDefaults.colors(thumbColor = PurpleLight, activeTrackColor = PurpleLight)
        )
    }
}

@Composable
private fun TrendingFilterRowMinYear(
    minYear: Int,
    minYearBound: Int,
    maxYearBound: Int,
    viewModel: TrendingViewModel
) {
    val effectiveMin = minOf(minYearBound, maxYearBound)
    val effectiveMax = maxOf(minYearBound, maxYearBound)
    val initialVal = if (minYear <= 0) effectiveMin.toFloat() else minYear.toFloat().coerceIn(effectiveMin.toFloat(), effectiveMax.toFloat())
    var sliderVal by remember(minYear, effectiveMin, effectiveMax) { mutableFloatStateOf(initialVal) }
    val steps = (effectiveMax - effectiveMin - 1).coerceAtLeast(0)
    val actualSteps = if (steps > 100) 0 else steps
    val trackRange = effectiveMin.toFloat()..effectiveMax.toFloat()
    val minYearSliderState = key(effectiveMin, effectiveMax, actualSteps) {
        rememberSliderState(
            value = sliderVal,
            steps = actualSteps,
            trackRange = trackRange
        )
    }
    minYearSliderState.value = sliderVal

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Minimum Year", color = TextPrimary, fontSize = 14.sp)
            Text(
                text = if (sliderVal <= effectiveMin.toFloat() && minYear <= 0) "Any" else sliderVal.toInt().toString(),
                color = PurpleLight,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            state = minYearSliderState,
            onValueChange = { sliderVal = it },
            onValueChangeFinished = { viewModel.setTrendingMinYear(sliderVal.toInt()) },
            colors = SliderDefaults.colors(thumbColor = PurpleLight, activeTrackColor = PurpleLight)
        )
    }
}

@Composable
private fun TrendingFilterRowHasDvd(
    hasDvd: Boolean,
    viewModel: TrendingViewModel
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = { viewModel.toggleTrendingHasDvd() }),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Has DVD / Digital Release", color = TextPrimary, fontSize = 14.sp)
        Checkbox(
            checked = hasDvd,
            onCheckedChange = { viewModel.toggleTrendingHasDvd() }
        )
    }
}

@Composable
private fun TrendingTopBarActions(
    searchDisplayMode: SearchBarDisplayMode,
    isFilterOpen: Boolean,
    onOpenSearch: () -> Unit,
    onToggleFilters: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (searchDisplayMode == SearchBarDisplayMode.HIDDEN) {
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("search_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search Trending",
                    tint = Color.White
                )
            }
        }
        IconButton(
            onClick = onToggleFilters,
            modifier = Modifier.testTag("filter_button")
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = "Filters",
                tint = if (isFilterOpen) PurpleLight else Color.White
            )
        }
    }
}
