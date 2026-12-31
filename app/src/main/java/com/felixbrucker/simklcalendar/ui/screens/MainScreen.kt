package com.felixbrucker.simklcalendar.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.felixbrucker.simklcalendar.ui.composable.SettingsStorageWarningDialog
import com.felixbrucker.simklcalendar.ui.theme.YellowWarning
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.LazyPagingItems
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.model.WatchlistStatus
import com.felixbrucker.simklcalendar.data.network.SimklSearchItem
import com.felixbrucker.simklcalendar.data.repository.ActiveDownloadProgressMetrics
import com.felixbrucker.simklcalendar.ui.viewmodel.SimklSearchViewModel
import com.felixbrucker.simklcalendar.ui.composable.ExpressivePullToRefreshBox
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.lazy.LazyListState
import com.felixbrucker.simklcalendar.ui.composable.VerticalScrollbar
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.paging.compose.itemKey
import com.felixbrucker.simklcalendar.data.database.entities.CalendarItemWithWatchlist
import com.felixbrucker.simklcalendar.data.preferences.MainUiPreferences
import com.felixbrucker.simklcalendar.data.preferences.ViewMode
import com.felixbrucker.simklcalendar.data.util.PermissionUtil
import com.felixbrucker.simklcalendar.ui.composable.AnimatedMenuButton
import com.felixbrucker.simklcalendar.ui.composable.FilterSidebarLayout
import com.felixbrucker.simklcalendar.ui.theme.ErrorPink
import com.felixbrucker.simklcalendar.ui.theme.OutlineVariant
import com.felixbrucker.simklcalendar.ui.theme.PurpleLight
import com.felixbrucker.simklcalendar.ui.theme.SurfaceContainer
import com.felixbrucker.simklcalendar.ui.theme.SurfaceDark
import com.felixbrucker.simklcalendar.ui.theme.SurfacePurple
import com.felixbrucker.simklcalendar.ui.theme.SurfacePurpleVariant
import com.felixbrucker.simklcalendar.ui.theme.TextGreyLight
import com.felixbrucker.simklcalendar.ui.theme.TextGrey
import com.felixbrucker.simklcalendar.ui.theme.TextPrimary
import com.felixbrucker.simklcalendar.ui.theme.TextSubtle
import com.felixbrucker.simklcalendar.ui.viewmodel.CalendarViewModel
import com.felixbrucker.simklcalendar.ui.composable.MediaTypeBadge
import com.felixbrucker.simklcalendar.ui.composable.MediaRatingsRow
import com.felixbrucker.simklcalendar.ui.composable.MediaTypeFilterChips
import com.felixbrucker.simklcalendar.ui.composable.AutoDownloadStatusContent
import com.felixbrucker.simklcalendar.ui.composable.DownloadProgressContent
import com.felixbrucker.simklcalendar.ui.composable.SearchBarDisplayMode
import com.felixbrucker.simklcalendar.ui.composable.StatusSlotItem
import com.felixbrucker.simklcalendar.ui.composable.TopAppBarStatusSlot
import com.felixbrucker.simklcalendar.ui.composable.TopAppBarTitleSectionWithExpandableSearch
import com.felixbrucker.simklcalendar.ui.composable.PersistentNotificationTopAppBarAction
import com.felixbrucker.simklcalendar.ui.composable.WatchlistOverlayPoster
import com.felixbrucker.simklcalendar.ui.icons.EmergencyHome
import com.felixbrucker.simklcalendar.ui.viewmodel.WatchlistTableItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds


@Composable
fun MainScreen(
    viewModel: CalendarViewModel,
    onNavigateToSettings: () -> Unit,
    onNavigateToTrending: () -> Unit,
    onNavigateToDiscover: () -> Unit,
    onNavigateToReleaseDetail: (CalendarItemWithWatchlist) -> Unit,
    onNavigateToWatchlistItemDetail: (WatchlistTableItem) -> Unit,
    onNavigateToDetail: (Int, MediaType) -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val context = LocalContext.current
    val totalFilteredCalendarItems by viewModel.totalFilteredCalendarItems.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val shouldShowAutoDownloadStatus by viewModel.shouldShowAutoDownloadStatus.collectAsState()
    val isSearchingWantedTorrents by viewModel.isSearchingWantedTorrents.collectAsState()
    val autoDownloadStatus by viewModel.autoDownloadStatus.collectAsState()
    val isDownloaderInstalled by viewModel.isTorrentServiceInstalled.collectAsState()
    val hasWantedCalendarItems by viewModel.hasWantedCalendarItems.collectAsState()
    val userToken by viewModel.userToken.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    val density = LocalDensity.current
    val windowInfo = LocalWindowInfo.current
    val isSmallScreen = with(density) { windowInfo.containerSize.width.toDp() } < 600.dp

    val uiPreferences by viewModel.uiPreferences.collectAsState()
    val isFilterSidebarOpen = uiPreferences.calendarFilterSidebarVisible
    val viewMode by viewModel.viewMode.collectAsState()

    val calendarListState = rememberLazyListState()
    val tableListState = rememberLazyListState()

    val username = userToken?.username.takeIf { !it.isNullOrBlank() } ?: "Unknown"

    val apiSearchViewModel: SimklSearchViewModel = hiltViewModel()
    val apiSearchQuery by apiSearchViewModel.searchQuery.collectAsState()
    val apiLastSearchedQuery by apiSearchViewModel.lastSearchedQuery.collectAsState()
    val apiSearchResults = apiSearchViewModel.searchResults.collectAsLazyPagingItems()
    val watchlistStatusMap by apiSearchViewModel.watchlistStatusMap.collectAsState()

    // Search UI State
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var isApiSearchActive by rememberSaveable { mutableStateOf(false) }
    val imeAction = remember(isApiSearchActive) {
        if (isApiSearchActive) ImeAction.Search else ImeAction.Done
    }
    var isSearchFocused by rememberSaveable { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()

    // Monitor IME visibility to handle keyboard dismiss
    val isImeVisible = WindowInsets.isImeVisible
    LaunchedEffect(isImeVisible) {
        if (!isImeVisible && isSearchFocused) {
            focusManager.clearFocus()
            isSearchFocused = false
            if (searchQuery.isBlank()) {
                isSearchActive = false
            }
        }
    }

    // Determine current display mode
    val effectiveSearchDisplayMode = when {
        isApiSearchActive || isSearchActive || isSearchFocused -> SearchBarDisplayMode.EXPANDED
        else -> SearchBarDisplayMode.HIDDEN
    }

    val activeSearchQuery = if (isApiSearchActive) apiSearchQuery else searchQuery

    // Back handler to exit search or clear query
    BackHandler(enabled = isApiSearchActive || isSearchActive || searchQuery.isNotBlank()) {
        if (isApiSearchActive) {
            if (apiSearchQuery.isNotBlank()) {
                apiSearchViewModel.clearSearchQuery()
            }
            isApiSearchActive = false
        } else {
            if (searchQuery.isNotBlank()) {
                viewModel.clearSearchQuery()
            }
            isSearchActive = false
            isSearchFocused = false
        }
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    val snackbarHostState = remember { SnackbarHostState() }

    val alarmPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        // Re-check permission if needed
    }

    val notificationPrefs by viewModel.notificationPreferences.collectAsState()

    LaunchedEffect(notificationPrefs.useExactAlarms) {
        val useExact = notificationPrefs.useExactAlarms

        if (useExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!PermissionUtil.hasExactAlarmPermission(context)) {
                val result = snackbarHostState.showSnackbar(
                    message = "Exact alarms are enabled but permission is missing.",
                    actionLabel = "Grant",
                    duration = SnackbarDuration.Long
                )
                if (result == SnackbarResult.ActionPerformed) {
                    alarmPermissionLauncher.launch(PermissionUtil.getExactAlarmPermissionIntent(context))
                }
            }
        }
    }

    val isNearRetainSpace by viewModel.isNearRetainSpaceFlow.collectAsState()
    val downloadProgress by viewModel.activeDownloadProgress.collectAsState()
    var showStorageWarningDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        TopAppBarTitleSectionWithExpandableSearch(
                            searchDisplayMode = effectiveSearchDisplayMode,
                            searchQuery = activeSearchQuery,
                            searchQueryPlaceholder = "Search show, episode, movie...",
                            focusRequester = focusRequester,
                            onSearchQueryChange = {
                                if (isApiSearchActive) {
                                    apiSearchViewModel.setSearchQuery(it)
                                } else {
                                    viewModel.setSearchQuery(it)
                                }
                            },
                            onFocusChanged = { isSearchFocused = it },
                            onSearch = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                isSearchFocused = false
                            },
                            onClearSearch = {
                                if (isApiSearchActive) {
                                    if (apiSearchQuery.isNotEmpty()) {
                                        apiSearchViewModel.clearSearchQuery()
                                    } else {
                                        isApiSearchActive = false
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                    }
                                } else {
                                    viewModel.clearSearchQuery()
                                    isSearchActive = false
                                    isSearchFocused = false
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                            },
                            imeAction = imeAction,
                            isLoading = isApiSearchActive && apiSearchQuery.isNotBlank() && apiSearchResults.loadState.refresh is LoadState.Loading
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val statusItems = rememberMainStatusSlotItems(
                                    shouldShowAutoDownloadStatus = shouldShowAutoDownloadStatus,
                                    isSearchingWantedTorrents = isSearchingWantedTorrents,
                                    autoDownloadStatus = autoDownloadStatus,
                                    downloadProgress = downloadProgress,
                                    onOpenDownloader = { viewModel.openTorrentDownloaderApp() },
                                )
                                val isTitleBarVisible = !isSmallScreen || statusItems.isEmpty()

                                MainDefaultTitleBar(
                                    visible = isTitleBarVisible,
                                    username = username,
                                )
                                TopAppBarStatusSlot(
                                    items = statusItems,
                                    visible = effectiveSearchDisplayMode == SearchBarDisplayMode.HIDDEN,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    },
                    actions = {
                        if (effectiveSearchDisplayMode == SearchBarDisplayMode.HIDDEN) {
                            if (isNearRetainSpace) {
                                IconButton(
                                    onClick = { showStorageWarningDialog = true },
                                    modifier = Modifier.testTag("storage_warning_button")
                                ) {
                                    Icon(
                                        imageVector = EmergencyHome,
                                        contentDescription = "Storage warning",
                                        tint = YellowWarning
                                    )
                                }
                            }
                            if (isDownloaderInstalled && hasWantedCalendarItems) {
                                MainAutoDownloadActionButton(
                                    visible = !shouldShowAutoDownloadStatus,
                                    onRunAutoDownload = { viewModel.runAutoDownloadManual() }
                                )
                            }

                            PersistentNotificationTopAppBarAction()

                            IconButton(
                                onClick = {
                                    isSearchActive = true
                                    coroutineScope.launch {
                                        delay(100.milliseconds)
                                        focusRequester.requestFocus()
                                        keyboardController?.show()
                                    }
                                },
                                modifier = Modifier.testTag("search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search Calendar",
                                    tint = Color.White
                                )
                            }

                            if (isSmallScreen) {
                                MainMobileMenuButton(
                                    onToggleFilterSidebar = { viewModel.toggleCalendarFilterSidebarVisible() },
                                    onNavigateToTrending = onNavigateToTrending,
                                    onNavigateToDiscover = onNavigateToDiscover,
                                    onNavigateToSettings = onNavigateToSettings,
                                    onOpenApiSearch = {
                                        isApiSearchActive = true
                                        coroutineScope.launch {
                                            delay(100.milliseconds)
                                            focusRequester.requestFocus()
                                            keyboardController?.show()
                                        }
                                    }
                                )
                            } else {
                                IconButton(
                                    onClick = { viewModel.toggleCalendarFilterSidebarVisible() },
                                    modifier = Modifier.testTag("filter_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = "Filters",
                                        tint = if (isFilterSidebarOpen) PurpleLight else Color.White
                                    )
                                }
                                IconButton(
                                    onClick = onNavigateToTrending,
                                    modifier = Modifier.testTag("trending_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                        contentDescription = "Trending",
                                        tint = Color.White
                                    )
                                }
                                IconButton(
                                    onClick = onNavigateToDiscover,
                                    modifier = Modifier.testTag("discover_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Explore,
                                        contentDescription = "Discover",
                                        tint = Color.White
                                    )
                                }
                                ApiSearchButton(
                                    onClick = {
                                        isApiSearchActive = true
                                        coroutineScope.launch {
                                            delay(100.milliseconds)
                                            focusRequester.requestFocus()
                                            keyboardController?.show()
                                        }
                                    }
                                )
                                IconButton(
                                    onClick = onNavigateToSettings,
                                    modifier = Modifier.testTag("settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Settings",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = SurfaceDark,
                        titleContentColor = Color.White
                    )
                )
            },
            containerColor = SurfaceDark
        ) { innerPadding ->
            FilterSidebarLayout(
                isFilterOpen = isFilterSidebarOpen,
                onDismissFilter = { viewModel.toggleCalendarFilterSidebarVisible() },
                sidebarContent = {
                    CalendarFilterSidebarContent(
                        viewMode = viewMode,
                        uiPreferences = uiPreferences,
                        viewModel = viewModel
                    )
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    ExpressivePullToRefreshBox(
                        isRefreshing = isSyncing,
                        onRefresh = { viewModel.syncLocalCalendar() },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Search Results Status Pill (when searching)
                            if (searchQuery.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Results for \"$searchQuery\" ($totalFilteredCalendarItems)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = PurpleLight
                                    )
                                    Text(
                                        text = "Clear",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ErrorPink,
                                        modifier = Modifier.clickable {
                                            viewModel.clearSearchQuery()
                                            isSearchActive = false
                                            isSearchFocused = false
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Conditionally render Calendar View or Table View with slide transitions
                            AnimatedContent(
                                targetState = viewMode,
                                transitionSpec = {
                                    if (targetState == ViewMode.TABLE) {
                                        slideInHorizontally { width -> width } + fadeIn() togetherWith
                                            slideOutHorizontally { width -> -width } + fadeOut()
                                    } else {
                                        slideInHorizontally { width -> -width } + fadeIn() togetherWith
                                            slideOutHorizontally { width -> width } + fadeOut()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                label = "view_mode_content_transition"
                            ) { mode ->
                                if (mode == ViewMode.CALENDAR) {
                                    CalendarView(
                                        viewModel = viewModel,
                                        onNavigateToShowDetail = onNavigateToReleaseDetail,
                                        lazyListState = calendarListState,
                                        sharedTransitionScope = sharedTransitionScope,
                                        animatedVisibilityScope = animatedVisibilityScope
                                    )
                                } else {
                                    TrackedWatchlistTableView(
                                        viewModel = viewModel,
                                        onNavigateToSeriesDetail = onNavigateToWatchlistItemDetail,
                                        lazyListState = tableListState,
                                        sharedTransitionScope = sharedTransitionScope,
                                        animatedVisibilityScope = animatedVisibilityScope
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isApiSearchActive,
                        enter = fadeIn(animationSpec = tween(250)),
                        exit = fadeOut(animationSpec = tween(200))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.8f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        isApiSearchActive = false
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                    }
                                )
                        ) {
                            ApiSearchResultsList(
                                searchResults = apiSearchResults,
                                watchlistStatusMap = watchlistStatusMap,
                                searchQuery = apiSearchQuery,
                                lastSearchedQuery = apiLastSearchedQuery,
                                onUpdateDisplayedIds = { apiSearchViewModel.updateDisplayedSimklIds(it) },
                                onNavigateToDetail = { simklId, mediaType ->
                                    onNavigateToDetail(simklId, mediaType)
                                },
                                onClearSearchQuery = {
                                    apiSearchViewModel.clearSearchQuery()
                                }
                            )
                        }
                    }
                }
            }
        }

        val currentListState = if (viewMode == ViewMode.CALENDAR) calendarListState else tableListState
        FloatingViewModeToggleContainer(
            viewMode = viewMode,
            listState = currentListState,
            isApiSearchActive = isApiSearchActive,
            isFilterSidebarOpen = isFilterSidebarOpen,
            isSmallScreen = isSmallScreen,
            onViewModeChange = { viewModel.setViewMode(it) },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        if (showStorageWarningDialog) {
            SettingsStorageWarningDialog(
                onDismiss = { showStorageWarningDialog = false }
            )
        }
    }
}


@Composable
private fun rememberMainStatusSlotItems(
    shouldShowAutoDownloadStatus: Boolean,
    isSearchingWantedTorrents: Boolean,
    autoDownloadStatus: String,
    downloadProgress: ActiveDownloadProgressMetrics?,
    onOpenDownloader: () -> Unit,
): List<StatusSlotItem> {
    return remember(
        shouldShowAutoDownloadStatus,
        isSearchingWantedTorrents,
        autoDownloadStatus,
        downloadProgress,
        onOpenDownloader,
    ) {
        val items = mutableListOf<StatusSlotItem>()
        if (downloadProgress != null && downloadProgress.pendingDownloadsSizeBytes > 0L) {
            items.add(
                StatusSlotItem(
                    key = "download_progress",
                    content = {
                        DownloadProgressContent(
                            inProgressDownloads = downloadProgress.inProgressDownloads,
                            totalBytes = downloadProgress.pendingDownloadsSizeBytes,
                            onOpenDownloader = onOpenDownloader,
                        )
                    },
                )
            )
        }
        if (shouldShowAutoDownloadStatus) {
            items.add(
                StatusSlotItem(
                    key = "auto_download",
                    content = {
                        AutoDownloadStatusContent(
                            statusText = autoDownloadStatus,
                            isSearching = isSearchingWantedTorrents,
                        )
                    },
                )
            )
        }
        items.toList()
    }
}

@Composable
private fun MainDefaultTitleBar(
    visible: Boolean,
    username: String,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(
            initialOffsetX = { -it },
            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        ) + fadeIn(animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)),
        exit = slideOutHorizontally(
            targetOffsetX = { -it },
            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        ) + fadeOut(animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)),
        modifier = modifier,
    ) {
        MainTitleTextColumn(username = username)
    }
}

@Composable
private fun MainTitleTextColumn(
    username: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Simkl Calendar",
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "Hi, $username • Tracked Schedule",
            fontSize = 12.sp,
            color = TextSubtle,
            fontWeight = FontWeight.Normal,
            lineHeight = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MainAutoDownloadActionButton(
    visible: Boolean,
    onRunAutoDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        ) + fadeIn(animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)),
        exit = slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
            ) + fadeOut(animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)),
        modifier = modifier,
    ) {
        IconButton(
            onClick = onRunAutoDownload,
            modifier = Modifier.testTag("auto_download_button"),
        ) {
            Icon(
                imageVector = Icons.Default.Download,
                contentDescription = "Search Wanted Episodes",
                tint = Color.White,
            )
        }
    }
}

@Composable
private fun FloatingViewModeToggleContainer(
    viewMode: ViewMode,
    listState: LazyListState,
    isApiSearchActive: Boolean,
    isFilterSidebarOpen: Boolean,
    isSmallScreen: Boolean,
    onViewModeChange: (ViewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val isToggleVisible = rememberToggleVisibility(listState = listState) &&
        !isApiSearchActive &&
        !(isFilterSidebarOpen && isSmallScreen)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 32.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = isToggleVisible,
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(300)) + fadeOut(animationSpec = tween(300))
        ) {
            Box(
                modifier = Modifier
                    .shadow(elevation = 18.dp, shape = RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .background(SurfaceContainer)
                    .border(1.dp, OutlineVariant, RoundedCornerShape(24.dp))
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                ViewModeToggle(
                    viewMode = viewMode,
                    onViewModeChange = onViewModeChange
                )
            }
        }
    }
}

@Composable
private fun rememberToggleVisibility(listState: LazyListState): Boolean {
    var isToggleVisible by remember { mutableStateOf(true) }

    LaunchedEffect(listState) {
        var lastIndex = listState.firstVisibleItemIndex
        var lastOffset = listState.firstVisibleItemScrollOffset
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                if (index == 0 && offset == 0) {
                    isToggleVisible = true
                } else if (index > lastIndex) {
                    isToggleVisible = false
                } else if (index < lastIndex) {
                    isToggleVisible = true
                } else {
                    val diff = offset - lastOffset
                    if (diff > 5) {
                        isToggleVisible = false
                    } else if (diff < -5) {
                        isToggleVisible = true
                    }
                }
                lastIndex = index
                lastOffset = offset
            }
    }
    return isToggleVisible
}

@Composable
private fun CalendarFilterSidebarContent(
    viewMode: ViewMode,
    uiPreferences: MainUiPreferences,
    viewModel: CalendarViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        MediaTypeFilterChips(
            showTv = uiPreferences.filterShowTv,
            showAnime = uiPreferences.filterShowAnime,
            showMovies = uiPreferences.filterShowMovies,
            onToggleShowTv = { viewModel.toggleShowTv() },
            onToggleShowAnime = { viewModel.toggleShowAnime() },
            onToggleShowMovies = { viewModel.toggleShowMovies() }
        )
        CalendarFilterOptions(
            viewMode = viewMode,
            uiPreferences = uiPreferences,
            viewModel = viewModel
        )
    }
}



@Composable
private fun CalendarFilterOptions(
    viewMode: ViewMode,
    uiPreferences: MainUiPreferences,
    viewModel: CalendarViewModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (viewMode == ViewMode.TABLE) {
            CalendarFilterCheckboxRow(
                label = "Only Unwatched",
                checked = uiPreferences.filterOnlyUnwatched,
                onCheckedChange = { viewModel.toggleShowOnlyUnwatched() }
            )
        }
        if (viewMode == ViewMode.CALENDAR) {
            CalendarFilterCheckboxRow(
                label = "Only Season Premieres",
                checked = uiPreferences.filterOnlyPremieres,
                onCheckedChange = { viewModel.toggleOnlySeasonPremieres() }
            )
            CalendarFilterCheckboxRow(
                label = "Only Season Finales",
                checked = uiPreferences.filterOnlyFinales,
                onCheckedChange = { viewModel.toggleOnlySeasonFinales() }
            )
            CalendarFilterCheckboxRow(
                label = "Has DVD / Digital Release",
                checked = uiPreferences.filterOnlyDigitalDvd,
                onCheckedChange = { viewModel.toggleOnlyDigitalDvd() }
            )
            HorizontalDivider(color = OutlineVariant)
            CalendarFilterCheckboxRow(
                label = "Only Notifications Enabled",
                checked = uiPreferences.filterOnlyNotifications,
                onCheckedChange = { viewModel.toggleOnlyNotifications() }
            )
        }
    }
}

@Composable
private fun CalendarFilterCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCheckedChange),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextPrimary, fontSize = 14.sp)
        Checkbox(
            checked = checked,
            onCheckedChange = { onCheckedChange() }
        )
    }
}

@Composable
private fun ViewModeToggle(
    viewMode: ViewMode,
    onViewModeChange: (ViewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val isCalendar = viewMode == ViewMode.CALENDAR
    val containerWidth = 180.dp
    val containerHeight = 40.dp
    val badgeWidth = containerWidth * 3 / 5

    Box(
        modifier = modifier
            .height(containerHeight)
            .width(containerWidth)
            .clip(RoundedCornerShape(containerHeight / 2))
            .background(SurfaceDark)
    ) {
        // Animated Selection Badge
        val targetOffset = if (isCalendar) 0.dp else containerWidth - badgeWidth
        val animatedOffset by animateDpAsState(
            targetValue = targetOffset,
            animationSpec = tween(300, easing = FastOutSlowInEasing),
            label = "selection_badge_offset"
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(animatedOffset.roundToPx(), 0) }
                .fillMaxHeight()
                .width(badgeWidth)
                .clip(RoundedCornerShape((containerHeight) / 2))
                .background(PurpleLight)
        )

        // Content Row
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Calendar Side
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (isCalendar) {
                            return@clickable
                        }
                        onViewModeChange(ViewMode.CALENDAR)
                    },
                horizontalArrangement = if (isCalendar) Arrangement.End else Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = if (isCalendar) SurfacePurple else TextSubtle,
                    modifier = Modifier.size(18.dp)
                )
                AnimatedVisibility(
                    visible = isCalendar,
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally()
                ) {
                    Text(
                        text = "Calendar",
                        color = SurfacePurple,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 6.dp),
                        maxLines = 1
                    )
                }
            }

            // Library Side
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (!isCalendar) {
                            return@clickable
                        }
                        onViewModeChange(ViewMode.TABLE)
                    },
                horizontalArrangement = if (!isCalendar) Arrangement.Start else Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.TableChart,
                    contentDescription = null,
                    tint = if (!isCalendar) SurfacePurple else TextSubtle,
                    modifier = Modifier.size(18.dp)
                )
                AnimatedVisibility(
                    visible = !isCalendar,
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally()
                ) {
                    Text(
                        text = "Library",
                        color = SurfacePurple,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 6.dp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}


@Composable
fun ApiSearchButton(
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag("api_search_button")
    ) {
        Icon(
            imageVector = Icons.Default.TravelExplore,
            contentDescription = "Global Search",
            tint = Color.White
        )
    }
}

@Composable
fun SearchItemCard(
    item: SimklSearchItem,
    watchlistStatus: WatchlistStatus?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
        border = BorderStroke(1.dp, OutlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SearchItemPoster(item = item, watchlistStatus = watchlistStatus)
            Spacer(modifier = Modifier.width(12.dp))
            SearchItemDetails(item = item)
        }
    }
}

@Composable
fun SearchItemPoster(
    item: SimklSearchItem,
    watchlistStatus: WatchlistStatus?
) {
    WatchlistOverlayPoster(
        posterFragment = item.poster,
        contentDescription = "${item.displayTitle} Poster",
        watchlistStatus = watchlistStatus,
        modifier = Modifier
            .width(48.dp)
            .height(70.dp)
            .clip(RoundedCornerShape(6.dp)),
        iconSize = 22.dp
    )
}

@Composable
fun SearchItemDetails(
    item: SimklSearchItem
) {
    val sub = item.displaySubtitle
    val mediaType = item.mediaType
    val rating = item.rating
    val imdbRating = item.imdbRating
    val malRating = item.malRating
    val hasRating = listOfNotNull(rating, imdbRating, malRating).any { it > 0.0 }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MediaTypeBadge(mediaType = mediaType)
            Text(
                text = item.displayTitle,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        if (!sub.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = sub,
                fontSize = 12.sp,
                color = TextSubtle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        val subInfoText = remember(item) {
            buildList {
                item.year?.let { add(it.toString()) }
                item.parsedAnimeType?.displayName?.let { add(it) }
                item.epCount?.takeIf { it > 0 }?.let { count ->
                    add(if (count == 1) "1 Episode" else "$count Episodes")
                }
                item.parsedStatus?.displayName?.let { add(it) }
            }.joinToString(" • ")
        }

        if (hasRating || subInfoText.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (hasRating) {
                    MediaRatingsRow(
                        simklRating = rating,
                        imdbRating = imdbRating,
                        malRating = malRating,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        color = TextGrey,
                        logoHeight = 9.dp,
                        itemSpacing = 6.dp,
                        labelSpacing = 3.dp
                    )
                    if (subInfoText.isNotBlank()) {
                        Text(
                            text = "•",
                            fontSize = 11.sp,
                            color = TextGrey
                        )
                    }
                }
                if (subInfoText.isNotBlank()) {
                    Text(
                        text = subInfoText,
                        fontSize = 11.sp,
                        color = TextGrey,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }
        }
    }
}

@Composable
fun SearchItemSkeletonCard(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
        border = BorderStroke(1.dp, OutlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SkeletonPosterBox(alpha = alpha)
            Spacer(modifier = Modifier.width(12.dp))
            SkeletonDetailsColumn(alpha = alpha)
        }
    }
}

@Composable
fun SkeletonPosterBox(alpha: Float) {
    Box(
        modifier = Modifier
            .width(48.dp)
            .height(70.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(OutlineVariant.copy(alpha = alpha))
    )
}

@Composable
fun SkeletonDetailsColumn(alpha: Float) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .height(16.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(OutlineVariant.copy(alpha = alpha))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.4f)
                .height(12.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(OutlineVariant.copy(alpha = alpha))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.3f)
                .height(10.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(OutlineVariant.copy(alpha = alpha))
        )
    }
}

@Composable
fun ApiSearchEmptyState(
    searchQuery: String,
    onClearSearchQuery: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        ApiSearchEmptyContent(
            searchQuery = searchQuery,
            onClearSearchQuery = onClearSearchQuery
        )
    }
}

@Composable
fun ApiSearchEmptyContent(
    searchQuery: String,
    onClearSearchQuery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = if (searchQuery.isNotBlank()) Icons.Default.SearchOff else Icons.Default.Search,
            contentDescription = null,
            tint = SurfacePurpleVariant,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (searchQuery.isNotBlank()) {
                "No search results found for \"$searchQuery\""
            } else {
                "Type to search shows, movies, and anime..."
            },
            color = TextGreyLight,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (searchQuery.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = {
                    onClearSearchQuery()
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
            ) {
                Text("Clear Search Query", color = PurpleLight)
            }
        }
    }
}

@Composable
fun ApiSearchResultsList(
    searchResults: LazyPagingItems<SimklSearchItem>,
    watchlistStatusMap: Map<Int, WatchlistStatus>,
    searchQuery: String,
    lastSearchedQuery: String,
    onUpdateDisplayedIds: (List<Int>) -> Unit,
    onNavigateToDetail: (Int, MediaType) -> Unit,
    onClearSearchQuery: () -> Unit
) {
    val displayedIds = remember(searchResults.itemCount) {
        (0 until searchResults.itemCount).mapNotNull { index ->
            searchResults.peek(index)?.ids?.simklId
        }
    }

    LaunchedEffect(displayedIds) {
        onUpdateDisplayedIds(displayedIds)
    }

    ApiSearchResultsBody(
        searchResults = searchResults,
        watchlistStatusMap = watchlistStatusMap,
        searchQuery = searchQuery,
        lastSearchedQuery = lastSearchedQuery,
        onNavigateToDetail = onNavigateToDetail,
        onClearSearchQuery = onClearSearchQuery
    )
}

@Composable
fun ApiSearchResultsBody(
    searchResults: LazyPagingItems<SimklSearchItem>,
    watchlistStatusMap: Map<Int, WatchlistStatus>,
    searchQuery: String,
    lastSearchedQuery: String,
    onNavigateToDetail: (Int, MediaType) -> Unit,
    onClearSearchQuery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isNotLoading = searchResults.loadState.refresh is LoadState.NotLoading
    val hasSearchedCurrentQuery = searchQuery.isBlank() || (searchQuery.isNotBlank() && searchQuery == lastSearchedQuery)
    val showEmptyState = searchQuery.isBlank() || (isNotLoading && searchResults.itemCount == 0 && hasSearchedCurrentQuery)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SurfaceDark)
            .testTag("api_search_results_list")
    ) {
        if (showEmptyState) {
            ApiSearchEmptyState(
                searchQuery = searchQuery,
                onClearSearchQuery = onClearSearchQuery
            )
        } else {
            ApiSearchResultsLazyColumn(
                searchResults = searchResults,
                watchlistStatusMap = watchlistStatusMap,
                onNavigateToDetail = onNavigateToDetail
            )
        }
    }
}

@Composable
fun ApiSearchResultsLazyColumn(
    searchResults: LazyPagingItems<SimklSearchItem>,
    watchlistStatusMap: Map<Int, WatchlistStatus>,
    onNavigateToDetail: (Int, MediaType) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState()
) {
    Box(modifier = modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(
                count = searchResults.itemCount,
                key = searchResults.itemKey { it.ids.simklId }
            ) { index ->
                val item = searchResults[index]
                if (item != null) {
                    val watchlistStatus = watchlistStatusMap[item.ids.simklId]
                    SearchItemCard(
                        item = item,
                        watchlistStatus = watchlistStatus,
                        onClick = { onNavigateToDetail(item.ids.simklId, item.mediaType) },
                        modifier = Modifier.animateItem()
                    )
                } else {
                    SearchItemSkeletonCard(
                        modifier = Modifier.animateItem()
                    )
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

@Composable
private fun MainMobileMenuButton(
    onToggleFilterSidebar: () -> Unit,
    onNavigateToTrending: () -> Unit,
    onNavigateToDiscover: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onOpenApiSearch: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Box {
        AnimatedMenuButton(
            menuExpanded = menuExpanded,
            onClick = { menuExpanded = true },
            animationDurationMillis = 200
        )
        MainMobileDropdownMenu(
            expanded = menuExpanded,
            onDismiss = { menuExpanded = false },
            onToggleFilterSidebar = onToggleFilterSidebar,
            onNavigateToTrending = onNavigateToTrending,
            onNavigateToDiscover = onNavigateToDiscover,
            onNavigateToSettings = onNavigateToSettings,
            onOpenApiSearch = onOpenApiSearch
        )
    }
}

@Composable
private fun MainMobileDropdownMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onToggleFilterSidebar: () -> Unit,
    onNavigateToTrending: () -> Unit,
    onNavigateToDiscover: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onOpenApiSearch: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.background(SurfaceContainer)
    ) {
        MobileMenuFilterItem(
            onClick = {
                onDismiss()
                onToggleFilterSidebar()
            }
        )
        MobileMenuTrendingItem(
            onClick = {
                onDismiss()
                onNavigateToTrending()
            }
        )
        MobileMenuDiscoverItem(
            onClick = {
                onDismiss()
                onNavigateToDiscover()
            }
        )
        MobileMenuSearchItem(
            onClick = {
                onDismiss()
                onOpenApiSearch()
            }
        )
        MobileMenuSettingsItem(
            onClick = {
                onDismiss()
                onNavigateToSettings()
            }
        )
    }
}

@Composable
private fun MobileMenuFilterItem(
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = { Text("Filters", color = TextPrimary) },
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                tint = PurpleLight
            )
        }
    )
}

@Composable
private fun MobileMenuTrendingItem(
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = { Text("Trending", color = TextPrimary) },
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                contentDescription = null,
                tint = PurpleLight
            )
        }
    )
}

@Composable
private fun MobileMenuDiscoverItem(
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = { Text("Discover", color = TextPrimary) },
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Explore,
                contentDescription = null,
                tint = PurpleLight
            )
        }
    )
}

@Composable
private fun MobileMenuSearchItem(
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = { Text("Global Search", color = TextPrimary) },
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.TravelExplore,
                contentDescription = null,
                tint = PurpleLight
            )
        }
    )
}

@Composable
private fun MobileMenuSettingsItem(
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = { Text("Settings", color = TextPrimary) },
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null,
                tint = PurpleLight
            )
        }
    )
}


