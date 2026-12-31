package com.felixbrucker.simklcalendar.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import com.felixbrucker.simklcalendar.ui.composable.ExpressivePullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import com.felixbrucker.simklcalendar.ui.composable.FilterRowGenres
import com.felixbrucker.simklcalendar.ui.composable.FilterRowHasDvd
import com.felixbrucker.simklcalendar.ui.composable.FilterRowIncludeIgnored
import com.felixbrucker.simklcalendar.ui.composable.FilterRowMinRating
import com.felixbrucker.simklcalendar.ui.composable.FilterRowMinYear
import com.felixbrucker.simklcalendar.ui.composable.FilterSidebarLayout
import com.felixbrucker.simklcalendar.ui.composable.VerticalScrollbar
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.felixbrucker.simklcalendar.data.database.entities.TrendingMediaItem
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.model.TrendingPeriod
import com.felixbrucker.simklcalendar.data.model.WatchlistStatus
import com.felixbrucker.simklcalendar.data.preferences.TrendingUiPreferences
import com.felixbrucker.simklcalendar.ui.composable.MediaItemSkeletonCard
import com.felixbrucker.simklcalendar.ui.composable.MediaTypeFilterChips
import com.felixbrucker.simklcalendar.ui.composable.SearchBarDisplayMode
import com.felixbrucker.simklcalendar.ui.composable.SwipeToIgnoreContainer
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
    val trendingItems = viewModel.trendingMediaItems.collectAsLazyPagingItems()
    val ignoredSimklIds by viewModel.ignoredSimklIds.collectAsState()
    val watchlistStatusMap by viewModel.watchlistStatusMap.collectAsState()
    val uiPreferences by viewModel.uiPreferences.collectAsState()
    val trendingPeriod by viewModel.trendingPeriod.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val minYearBound by viewModel.minTrendingYear.collectAsState()
    val maxYearBound by viewModel.maxTrendingYear.collectAsState()

    val loadedSimklIds = remember(trendingItems.itemSnapshotList) {
        trendingItems.itemSnapshotList.items.map { it.trendingEntry.simklId }
    }
    LaunchedEffect(loadedSimklIds) {
        viewModel.updateDisplayedSimklIds(loadedSimklIds)
    }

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

    BackHandler(enabled = isSearchActive || searchQuery.isNotBlank()) {
        if (searchQuery.isNotBlank()) {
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
            ignoredSimklIds = ignoredSimklIds,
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
            onToggleIgnore = { simklId, isIgnored ->
                viewModel.toggleIgnoreMediaItem(simklId = simklId, isCurrentlyIgnored = isIgnored)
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
    trendingItems: LazyPagingItems<TrendingMediaItem>,
    ignoredSimklIds: Set<Int>,
    watchlistStatusMap: Map<Int, WatchlistStatus>,
    uiPreferences: TrendingUiPreferences,
    isRefreshing: Boolean,
    isFilterOpen: Boolean,
    listState: LazyListState,
    minYearBound: Int,
    maxYearBound: Int,
    onRefresh: () -> Unit,
    onDismissFilter: () -> Unit,
    onItemClick: (Int, MediaType) -> Unit,
    onToggleIgnore: (Int, Boolean) -> Unit,
    viewModel: TrendingViewModel,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?
) {
    FilterSidebarLayout(
        isFilterOpen = isFilterOpen,
        onDismissFilter = onDismissFilter,
        sidebarContent = {
            TrendingFilterSidebarContent(
                uiPreferences = uiPreferences,
                minYearBound = minYearBound,
                maxYearBound = maxYearBound,
                viewModel = viewModel
            )
        },
        modifier = modifier
    ) {
        TrendingMainContent(
            trendingItems = trendingItems,
            ignoredSimklIds = ignoredSimklIds,
            includeIgnored = uiPreferences.trendingIncludeIgnored,
            watchlistStatusMap = watchlistStatusMap,
            isRefreshing = isRefreshing,
            listState = listState,
            onRefresh = onRefresh,
            onItemClick = onItemClick,
            onToggleIgnore = onToggleIgnore,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope
        )
    }
}

@Composable
private fun TrendingMainContent(
    trendingItems: LazyPagingItems<TrendingMediaItem>,
    ignoredSimklIds: Set<Int>,
    includeIgnored: Boolean,
    watchlistStatusMap: Map<Int, WatchlistStatus>,
    isRefreshing: Boolean,
    listState: LazyListState,
    onRefresh: () -> Unit,
    onItemClick: (Int, MediaType) -> Unit,
    onToggleIgnore: (Int, Boolean) -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?
) {
    ExpressivePullToRefreshBox(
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
                    count = trendingItems.itemCount,
                    key = trendingItems.itemKey { it.trendingEntry.simklId }
                ) { index ->
                    val item = trendingItems[index]
                    if (item != null) {
                        val simklId = item.trendingEntry.simklId
                        TrendingListItem(
                            item = item,
                            watchlistStatus = watchlistStatusMap[simklId],
                            isIgnored = simklId in ignoredSimklIds,
                            includeIgnored = includeIgnored,
                            onToggleIgnore = onToggleIgnore,
                            onItemClick = onItemClick,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            modifier = Modifier.animateItem()
                        )
                    } else {
                        MediaItemSkeletonCard(modifier = Modifier.animateItem())
                    }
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
private fun TrendingListItem(
    item: TrendingMediaItem,
    watchlistStatus: WatchlistStatus?,
    isIgnored: Boolean,
    includeIgnored: Boolean,
    onToggleIgnore: (Int, Boolean) -> Unit,
    onItemClick: (Int, MediaType) -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    modifier: Modifier = Modifier
) {
    SwipeToIgnoreContainer(
        simklId = item.trendingEntry.simklId,
        isIgnored = isIgnored,
        includeIgnored = includeIgnored,
        onToggleIgnore = onToggleIgnore,
        modifier = modifier
    ) {
        TrendingItemCard(
            trendingItem = item,
            watchlistStatus = watchlistStatus,
            onItemClick = { clickedId, mediaType ->
                item.mediaItem?.let { MediaItemHolder.set(it) }
                onItemClick(clickedId, mediaType)
            },
            isIgnored = isIgnored,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope
        )
    }
}

@Composable
private fun TrendingFilterSidebarContent(
    uiPreferences: TrendingUiPreferences,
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

        FilterRowIncludeIgnored(
            includeIgnored = uiPreferences.trendingIncludeIgnored,
            onIncludeIgnoredToggled = { viewModel.toggleIncludeIgnored() }
        )

        FilterRowHasDvd(
            hasDvd = uiPreferences.trendingHasDvd,
            onHasDvdToggled = { viewModel.toggleTrendingHasDvd() }
        )

        FilterRowMinRating(
            minRating = uiPreferences.trendingMinRating,
            onMinRatingChanged = { viewModel.setTrendingMinRating(it) }
        )

        FilterRowMinYear(
            minYear = uiPreferences.trendingMinYear,
            minYearBound = minYearBound,
            maxYearBound = maxYearBound,
            onMinYearChanged = { viewModel.setTrendingMinYear(it) }
        )

        FilterRowGenres(
            availableGenres = availableGenres,
            includedGenres = uiPreferences.trendingIncludedGenres,
            excludedGenres = uiPreferences.trendingExcludedGenres,
            onCycleGenre = { viewModel.cycleGenreFilter(it) }
        )
    }
}

@Composable
private fun TrendingFilterRowMediaType(
    uiPreferences: TrendingUiPreferences,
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
