package com.felixbrucker.simklcalendar.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.felixbrucker.simklcalendar.data.database.entities.AnimeType
import com.felixbrucker.simklcalendar.data.database.entities.MediaItemWithDetails
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.preferences.DiscoverUiPreferences
import com.felixbrucker.simklcalendar.ui.composable.*
import com.felixbrucker.simklcalendar.ui.theme.*
import com.felixbrucker.simklcalendar.ui.viewmodel.DiscoverViewModel
import com.felixbrucker.simklcalendar.ui.viewmodel.MediaItemHolder
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun DiscoverScreen(
    viewModel: DiscoverViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (Int, MediaType) -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val discoverItems = viewModel.discoverMediaItems.collectAsLazyPagingItems()
    val ignoredSimklIds by viewModel.ignoredSimklIds.collectAsState()
    val uiPreferences by viewModel.uiPreferences.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val minYearBound by viewModel.minDiscoverYear.collectAsState()
    val maxYearBound by viewModel.maxDiscoverYear.collectAsState()

    var isSearchActive by remember { mutableStateOf(false) }
    var isSearchFocused by remember { mutableStateOf(false) }
    val isFilterSidebarOpen = uiPreferences.discoverFilterSidebarVisible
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
                        searchQueryPlaceholder = "Search discover items...",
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
                            Text("Discover", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    DiscoverTopBarActions(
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
                        onToggleFilters = { viewModel.toggleDiscoverFilterSidebarVisible() }
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
            )
        },
        containerColor = SurfaceDark
    ) { innerPadding ->
        DiscoverContentHost(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            discoverItems = discoverItems,
            ignoredSimklIds = ignoredSimklIds,
            uiPreferences = uiPreferences,
            isRefreshing = isRefreshing,
            isFilterOpen = isFilterSidebarOpen,
            listState = listState,
            minYearBound = minYearBound,
            maxYearBound = maxYearBound,
            onRefresh = { viewModel.refreshDiscover() },
            onDismissFilter = { viewModel.toggleDiscoverFilterSidebarVisible() },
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
private fun DiscoverContentHost(
    modifier: Modifier = Modifier,
    discoverItems: LazyPagingItems<MediaItemWithDetails>,
    ignoredSimklIds: Set<Int>,
    uiPreferences: DiscoverUiPreferences,
    isRefreshing: Boolean,
    isFilterOpen: Boolean,
    listState: LazyListState,
    minYearBound: Int,
    maxYearBound: Int,
    onRefresh: () -> Unit,
    onDismissFilter: () -> Unit,
    onItemClick: (Int, MediaType) -> Unit,
    onToggleIgnore: (Int, Boolean) -> Unit,
    viewModel: DiscoverViewModel,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?
) {
    FilterSidebarLayout(
        isFilterOpen = isFilterOpen,
        onDismissFilter = onDismissFilter,
        sidebarContent = {
            DiscoverFilterSidebarContent(
                uiPreferences = uiPreferences,
                minYearBound = minYearBound,
                maxYearBound = maxYearBound,
                viewModel = viewModel
            )
        },
        modifier = modifier
    ) {
        DiscoverMainContent(
            discoverItems = discoverItems,
            ignoredSimklIds = ignoredSimklIds,
            includeIgnored = uiPreferences.discoverIncludeIgnored,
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
private fun DiscoverMainContent(
    discoverItems: LazyPagingItems<MediaItemWithDetails>,
    ignoredSimklIds: Set<Int>,
    includeIgnored: Boolean,
    isRefreshing: Boolean,
    listState: LazyListState,
    onRefresh: () -> Unit,
    onItemClick: (Int, MediaType) -> Unit,
    onToggleIgnore: (Int, Boolean) -> Unit,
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
                    count = discoverItems.itemCount,
                    key = discoverItems.itemKey { it.mediaItem.simklId }
                ) { index ->
                    val item = discoverItems[index]
                    if (item != null) {
                        DiscoverListItem(
                            item = item,
                            isIgnored = item.mediaItem.simklId in ignoredSimklIds,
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
private fun DiscoverListItem(
    item: MediaItemWithDetails,
    isIgnored: Boolean,
    includeIgnored: Boolean,
    onToggleIgnore: (Int, Boolean) -> Unit,
    onItemClick: (Int, MediaType) -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    modifier: Modifier = Modifier
) {
    val simklId = item.mediaItem.simklId
    SwipeToIgnoreContainer(
        simklId = simklId,
        isIgnored = isIgnored,
        includeIgnored = includeIgnored,
        onToggleIgnore = onToggleIgnore,
        modifier = modifier
    ) {
        MediaItemCard(
            simklId = simklId,
            mediaType = item.mediaItem.mediaType,
            itemWithDetails = item,
            watchlistStatus = null,
            onItemClick = { clickedId, clickedType ->
                MediaItemHolder.set(item)
                onItemClick(clickedId, clickedType)
            },
            isIgnored = isIgnored,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope
        )
    }
}

@Composable
private fun DiscoverFilterSidebarContent(
    uiPreferences: DiscoverUiPreferences,
    minYearBound: Int,
    maxYearBound: Int,
    viewModel: DiscoverViewModel
) {
    val availableGenres by viewModel.availableGenres.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MediaTypeFilterChips(
            showTv = uiPreferences.discoverShowTv,
            showAnime = uiPreferences.discoverShowAnime,
            showMovies = uiPreferences.discoverShowMovies,
            onToggleShowTv = { viewModel.toggleShowTv() },
            onToggleShowAnime = { viewModel.toggleShowAnime() },
            onToggleShowMovies = { viewModel.toggleShowMovies() }
        )

        if (uiPreferences.discoverShowAnime) {
            val selectedAnimeTypes = remember(uiPreferences.discoverSelectedAnimeTypes) {
                uiPreferences.discoverSelectedAnimeTypes.map { AnimeType.fromKey(it) }.toSet()
            }
            FilterRowAnimeTypes(
                selectedAnimeTypes = selectedAnimeTypes,
                onToggleAnimeType = { viewModel.toggleAnimeType(it) }
            )
        }

        FilterRowHasDvd(
            hasDvd = uiPreferences.discoverHasDvd,
            onHasDvdToggled = { viewModel.toggleDiscoverHasDvd() }
        )

        FilterRowIncludeIgnored(
            includeIgnored = uiPreferences.discoverIncludeIgnored,
            onIncludeIgnoredToggled = { viewModel.toggleIncludeIgnored() }
        )

        FilterRowMinRating(
            minRating = uiPreferences.discoverMinRating,
            onMinRatingChanged = { viewModel.setDiscoverMinRating(it) }
        )

        FilterRowYearRange(
            minYear = uiPreferences.discoverMinYear,
            maxYear = uiPreferences.discoverMaxYear,
            minYearBound = minYearBound,
            maxYearBound = maxYearBound,
            onYearRangeChanged = { minYear, maxYear ->
                viewModel.setDiscoverYearRange(minYear, maxYear)
            }
        )

        FilterRowGenres(
            availableGenres = availableGenres,
            includedGenres = uiPreferences.discoverIncludedGenres,
            excludedGenres = uiPreferences.discoverExcludedGenres,
            onCycleGenre = { viewModel.cycleGenreFilter(it) }
        )
    }
}

@Composable
private fun DiscoverTopBarActions(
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
                    contentDescription = "Search Discover",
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
