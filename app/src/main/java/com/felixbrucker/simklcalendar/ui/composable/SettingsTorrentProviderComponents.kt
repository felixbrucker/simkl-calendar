package com.felixbrucker.simklcalendar.ui.composable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.network.TorrentProviderRegistry
import com.felixbrucker.simklcalendar.data.preferences.AutoDownloadPreferences
import com.felixbrucker.simklcalendar.data.preferences.TorrentProviderConfig
import com.felixbrucker.simklcalendar.ui.theme.OutlineVariant
import com.felixbrucker.simklcalendar.ui.theme.PurpleLight
import com.felixbrucker.simklcalendar.ui.theme.SurfaceSettingsCardDark
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

private val GreenIndicator = Color(0xFF4CAF50)
private val RedIndicator = Color(0xFFF44336)
private val GrayIndicator = Color(0xFF9E9E9E)
private val TextPrimary = Color.White
private val TextSubtle = Color(0xB3FFFFFF)
private val SurfaceDark = Color(0xFF1E1E2C)
private val SurfaceDisabled = Color(0xFF141420)

@Composable
fun AvailabilityIndicator(
    isAvailable: Boolean?,
    modifier: Modifier = Modifier
) {
    val color = when (isAvailable) {
        true -> GreenIndicator
        false -> RedIndicator
        null -> GrayIndicator
    }
    if (isAvailable == null) {
        CircularProgressIndicator(
            modifier = modifier.size(10.dp),
            color = GrayIndicator,
            strokeWidth = 1.5.dp
        )
    } else {
        Box(
            modifier = modifier
                .size(10.dp)
                .background(color = color, shape = CircleShape)
        )
    }
}

@Composable
fun ProviderDragHandle(
    isDragging: Boolean,
    isEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Default.DragHandle,
            contentDescription = "Reorder handle",
            tint = when {
                isDragging -> PurpleLight
                isEnabled -> TextSubtle
                else -> TextSubtle.copy(alpha = 0.3f)
            },
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun ProviderEditButton(
    onClick: () -> Unit,
    enabled: Boolean
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(32.dp)
    ) {
        Icon(Icons.Default.Edit, contentDescription = "Configure Provider", tint = TextPrimary)
    }
}

@Composable
fun ProviderTitleRow(
    displayName: String,
    isAvailable: Boolean?,
    isEnabled: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isEnabled) {
            AvailabilityIndicator(isAvailable = isAvailable)
        }
        Text(
            text = displayName,
            color = if (isEnabled) TextPrimary else TextSubtle.copy(alpha = 0.6f),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun TorrentProviderRowLeft(
    displayName: String,
    isAvailable: Boolean?,
    isEnabled: Boolean,
    isDragging: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ProviderDragHandle(isDragging = isDragging, isEnabled = isEnabled)
        ProviderTitleRow(
            displayName = displayName,
            isAvailable = isAvailable,
            isEnabled = isEnabled
        )
    }
}

@Composable
fun TorrentProviderRowRight(
    hasConfiguration: Boolean,
    isEnabled: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onOpenConfig: () -> Unit,
    enabled: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (hasConfiguration) {
            ProviderEditButton(onClick = onOpenConfig, enabled = enabled && isEnabled)
        }
        ExpressiveSwitch(
            checked = isEnabled,
            onCheckedChange = onToggleEnabled,
            enabled = enabled
        )
    }
}

@Composable
fun TorrentProviderRowInner(
    displayName: String,
    isAvailable: Boolean?,
    isEnabled: Boolean,
    isDraggingThis: Boolean,
    hasConfiguration: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onOpenConfig: () -> Unit,
    enabled: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TorrentProviderRowLeft(
            displayName = displayName,
            isAvailable = isAvailable,
            isEnabled = isEnabled,
            isDragging = isDraggingThis
        )
        TorrentProviderRowRight(
            hasConfiguration = hasConfiguration,
            isEnabled = isEnabled,
            onToggleEnabled = onToggleEnabled,
            onOpenConfig = onOpenConfig,
            enabled = enabled
        )
    }
}

@Composable
fun TorrentProviderRow(
    config: TorrentProviderConfig,
    providerInfo: TorrentProviderRegistry.ProviderInfo,
    isAvailable: Boolean?,
    isDraggingThis: Boolean,
    visualTranslationY: Float,
    onGloballyPositionedHeight: (Float) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onOpenConfig: () -> Unit,
    enabled: Boolean
) {
    val density = LocalDensity.current
    val cardColor = when {
        isDraggingThis -> SurfaceSettingsCardDark
        !config.enabled -> SurfaceDisabled
        else -> SurfaceDark
    }
    val borderColor = when {
        isDraggingThis -> PurpleLight
        !config.enabled -> OutlineVariant.copy(alpha = 0.3f)
        else -> OutlineVariant
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cardColor,
        border = BorderStroke(
            width = if (isDraggingThis) 1.5.dp else 1.dp,
            color = borderColor
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .zIndex(if (isDraggingThis) 10f else 1f)
            .onGloballyPositioned { if (it.size.height > 0) onGloballyPositionedHeight(it.size.height.toFloat()) }
            .graphicsLayer {
                translationY = visualTranslationY
                scaleX = if (isDraggingThis) 1.03f else 1f
                scaleY = if (isDraggingThis) 1.03f else 1f
                shadowElevation = if (isDraggingThis) with(density) { 8.dp.toPx() } else 0f
            }
            .pointerInput(config.id, enabled) {
                if (enabled) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { onDragStart() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount.y)
                        },
                        onDragEnd = { onDragEnd() },
                        onDragCancel = { onDragCancel() }
                    )
                }
            }
    ) {
        TorrentProviderRowInner(
            displayName = providerInfo.displayName,
            isAvailable = isAvailable,
            isEnabled = config.enabled,
            isDraggingThis = isDraggingThis,
            hasConfiguration = providerInfo.hasConfiguration,
            onToggleEnabled = onToggleEnabled,
            onOpenConfig = onOpenConfig,
            enabled = enabled
        )
    }
}

@Composable
fun TorrentProviderItemWrapper(
    config: TorrentProviderConfig,
    providerInfo: TorrentProviderRegistry.ProviderInfo,
    index: Int,
    isAvailable: Boolean?,
    currentDragging: Int?,
    targetIndex: Int?,
    dragOffsetY: Float,
    effectiveSlotHeight: Float,
    enabled: Boolean,
    onGloballyPositionedHeight: (Float) -> Unit,
    onDragStart: (Int) -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onOpenConfig: () -> Unit
) {
    val isDraggingThis = currentDragging == index
    val visualTranslationY by animateFloatAsState(
        targetValue = when {
            isDraggingThis -> dragOffsetY
            currentDragging != null && targetIndex != null -> {
                when {
                    currentDragging < targetIndex && index in (currentDragging + 1)..targetIndex -> -effectiveSlotHeight
                    currentDragging > targetIndex && index in targetIndex until currentDragging -> effectiveSlotHeight
                    else -> 0f
                }
            }
            else -> 0f
        },
        label = "reorder_trans_${config.id}"
    )

    TorrentProviderRow(
        config = config,
        providerInfo = providerInfo,
        isAvailable = isAvailable,
        isDraggingThis = isDraggingThis,
        visualTranslationY = visualTranslationY,
        onGloballyPositionedHeight = onGloballyPositionedHeight,
        onDragStart = { onDragStart(index) },
        onDrag = onDrag,
        onDragEnd = onDragEnd,
        onDragCancel = onDragCancel,
        onToggleEnabled = onToggleEnabled,
        onOpenConfig = onOpenConfig,
        enabled = enabled
    )
}

@Composable
fun TorrentProviderListContent(
    mergedConfigs: List<TorrentProviderConfig>,
    availabilityState: Map<String, Boolean?>,
    currentDragging: Int?,
    targetIndex: Int?,
    dragOffsetY: Float,
    effectiveSlotHeight: Float,
    enabled: Boolean,
    onGloballyPositionedHeight: (Float) -> Unit,
    onDragStart: (Int, String) -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit,
    onOpenConfig: (TorrentProviderRegistry.ProviderInfo) -> Unit
) {
    Column {
        mergedConfigs.forEachIndexed { index, config ->
            val info = TorrentProviderRegistry.getProviderInfo(config.id)
            if (info != null) {
                key(config.id) {
                    TorrentProviderItemWrapper(
                        config = config,
                        providerInfo = info,
                        index = index,
                        isAvailable = availabilityState[config.id],
                        currentDragging = currentDragging,
                        targetIndex = targetIndex,
                        dragOffsetY = dragOffsetY,
                        effectiveSlotHeight = effectiveSlotHeight,
                        enabled = enabled,
                        onGloballyPositionedHeight = onGloballyPositionedHeight,
                        onDragStart = { idx -> onDragStart(idx, config.id) },
                        onDrag = onDrag,
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragCancel,
                        onToggleEnabled = { isChecked -> onToggleEnabled(config.id, isChecked) },
                        onOpenConfig = { onOpenConfig(info) }
                    )
                }
            }
        }
    }
}

@Composable
fun TorrentProviderList(
    mergedConfigs: List<TorrentProviderConfig>,
    availabilityState: Map<String, Boolean?>,
    isDownloaderInstalled: Boolean,
    onReorder: (Int, Int) -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit,
    onOpenConfig: (TorrentProviderRegistry.ProviderInfo) -> Unit
) {
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var itemSlotHeightPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current

    val currentConfigsState by rememberUpdatedState(mergedConfigs)
    val currentDragging = draggingIndex
    val effectiveSlotHeight = if (itemSlotHeightPx > 0f) itemSlotHeightPx else with(density) { 60.dp.toPx() }
    val targetIndex = if (currentDragging != null && effectiveSlotHeight > 0f) {
        (currentDragging + (dragOffsetY / effectiveSlotHeight).roundToInt()).coerceIn(0, mergedConfigs.size - 1)
    } else null

    TorrentProviderListContent(
        mergedConfigs = mergedConfigs,
        availabilityState = availabilityState,
        currentDragging = currentDragging,
        targetIndex = targetIndex,
        dragOffsetY = dragOffsetY,
        effectiveSlotHeight = effectiveSlotHeight,
        enabled = isDownloaderInstalled,
        onGloballyPositionedHeight = { heightPx ->
            if (itemSlotHeightPx == 0f && heightPx > 0) {
                itemSlotHeightPx = heightPx + with(density) { 8.dp.toPx() }
            }
        },
        onDragStart = { idx, configId ->
            val actualIdx = currentConfigsState.indexOfFirst { it.id == configId }
            draggingIndex = if (actualIdx != -1) actualIdx else idx
            dragOffsetY = 0f
        },
        onDrag = { amount -> dragOffsetY += amount },
        onDragEnd = {
            val from = draggingIndex
            val list = currentConfigsState
            val to = if (from != null && effectiveSlotHeight > 0f && list.isNotEmpty()) {
                (from + (dragOffsetY / effectiveSlotHeight).roundToInt()).coerceIn(0, list.size - 1)
            } else null
            if (from != null && to != null && from != to) {
                onReorder(from, to)
            }
            draggingIndex = null
            dragOffsetY = 0f
        },
        onDragCancel = {
            draggingIndex = null
            dragOffsetY = 0f
        },
        onToggleEnabled = onToggleEnabled,
        onOpenConfig = onOpenConfig
    )
}

@Composable
fun MediaTypeTabRow(
    selectedMediaType: MediaType,
    onSelectMediaType: (MediaType) -> Unit,
    enabled: Boolean
) {
    val mediaTypes = listOf(MediaType.TV, MediaType.ANIME, MediaType.MOVIE)
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        mediaTypes.forEachIndexed { index, mediaType ->
            val isSelected = selectedMediaType == mediaType
            SegmentedButton(
                selected = isSelected,
                onClick = { onSelectMediaType(mediaType) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = mediaTypes.size),
                enabled = enabled
            ) {
                Text(mediaType.displayName)
            }
        }
    }
}

@Composable
fun BaseUrlDropdownItem(
    urlText: String,
    isAvailable: Boolean?,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AvailabilityIndicator(isAvailable = isAvailable)
                Text(urlText, color = TextPrimary, fontSize = 14.sp)
            }
        },
        onClick = onClick
    )
}

@Composable
fun SelectorTextWithIndicator(
    selectedText: String,
    isAvailable: Boolean?
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AvailabilityIndicator(isAvailable = isAvailable)
        Text(selectedText, color = TextPrimary, fontSize = 14.sp)
    }
}

@Composable
fun BaseUrlSelectorBox(
    selectedText: String,
    isAvailable: Boolean?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SurfaceDark,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onExpandedChange(!expanded) }
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SelectorTextWithIndicator(selectedText = selectedText, isAvailable = isAvailable)
            Icon(Icons.Default.ArrowDropDown, contentDescription = "Select Base URL", tint = TextPrimary)
        }
    }
}

@Composable
fun BaseUrlDropdownMenuList(
    expanded: Boolean,
    availableUrls: List<String>,
    urlAvailability: Map<String, Boolean?>,
    onDismissRequest: () -> Unit,
    onSelectOption: (String) -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = Modifier.fillMaxWidth(0.85f)
    ) {
        availableUrls.forEach { url ->
            BaseUrlDropdownItem(
                urlText = url,
                isAvailable = urlAvailability[url],
                onClick = { onSelectOption(url) }
            )
        }
        DropdownMenuItem(
            text = { Text("Manual / Custom URL", color = TextPrimary, fontSize = 14.sp) },
            onClick = { onSelectOption("Manual") }
        )
    }
}

@Composable
fun BaseUrlDropdownSection(
    selectedOption: String,
    availableUrls: List<String>,
    urlAvailability: Map<String, Boolean?>,
    manualUrlAvailability: Boolean?,
    onSelectOption: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val displayLabel = if (selectedOption == "Manual") "Manual / Custom URL" else selectedOption
    val isAvailable = if (selectedOption == "Manual") manualUrlAvailability else urlAvailability[selectedOption]

    Box(modifier = Modifier.fillMaxWidth()) {
        BaseUrlSelectorBox(
            selectedText = displayLabel,
            isAvailable = isAvailable,
            expanded = expanded,
            onExpandedChange = { expanded = it }
        )
        BaseUrlDropdownMenuList(
            expanded = expanded,
            availableUrls = availableUrls,
            urlAvailability = urlAvailability,
            onDismissRequest = { expanded = false },
            onSelectOption = {
                onSelectOption(it)
                expanded = false
            }
        )
    }
}

@Composable
fun ManualUrlInputField(
    customUrl: String,
    isAvailable: Boolean?,
    onUrlChange: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            AvailabilityIndicator(isAvailable = isAvailable)
            Text("Custom Base URL:", color = TextSubtle, fontSize = 12.sp)
        }
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = customUrl,
            onValueChange = onUrlChange,
            singleLine = true,
            placeholder = { Text("https://example.com") },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun DialogBodyContent(
    displayName: String,
    selectedOption: String,
    availableUrls: List<String>,
    urlAvailability: Map<String, Boolean?>,
    manualUrlText: String,
    manualUrlAvailability: Boolean?,
    onSelectOption: (String) -> Unit,
    onManualUrlChange: (String) -> Unit
) {
    Column {
        Text("Select or specify the Base URL for $displayName:", fontSize = 13.sp, color = TextSubtle)
        Spacer(modifier = Modifier.height(8.dp))
        BaseUrlDropdownSection(
            selectedOption = selectedOption,
            availableUrls = availableUrls,
            urlAvailability = urlAvailability,
            manualUrlAvailability = manualUrlAvailability,
            onSelectOption = onSelectOption
        )
        if (selectedOption == "Manual") {
            ManualUrlInputField(
                customUrl = manualUrlText,
                isAvailable = manualUrlAvailability,
                onUrlChange = onManualUrlChange
            )
        }
    }
}

@Composable
private fun rememberDropdownUrlAvailability(
    providerInfo: TorrentProviderRegistry.ProviderInfo,
    mediaType: MediaType,
    checkAvailability: suspend (String, String?, MediaType?) -> Boolean
): Map<String, Boolean?> {
    val availableUrls = providerInfo.availableBaseUrls
    var urlAvailability by remember { mutableStateOf<Map<String, Boolean?>>(emptyMap()) }
    LaunchedEffect(availableUrls) {
        coroutineScope {
            availableUrls.forEach { url ->
                launch {
                    val result = checkAvailability(providerInfo.id, url, mediaType)
                    urlAvailability = urlAvailability + (url to result)
                }
            }
        }
    }
    return urlAvailability
}

@Composable
fun ProviderConfigDialog(
    providerInfo: TorrentProviderRegistry.ProviderInfo,
    currentCustomBaseUrl: String?,
    mediaType: MediaType,
    checkAvailability: suspend (String, String?, MediaType?) -> Boolean,
    onSave: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val availableUrls = providerInfo.availableBaseUrls
    val isInitiallyManual = !currentCustomBaseUrl.isNullOrBlank() && !availableUrls.contains(currentCustomBaseUrl)
    var selectedOption by remember {
        mutableStateOf(
            if (isInitiallyManual) "Manual"
            else currentCustomBaseUrl ?: providerInfo.defaultBaseUrl ?: availableUrls.firstOrNull() ?: "Manual"
        )
    }
    var manualUrlText by remember { mutableStateOf(currentCustomBaseUrl ?: "") }
    val urlAvailability = rememberDropdownUrlAvailability(providerInfo, mediaType, checkAvailability)
    var manualUrlAvailability by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(manualUrlText, selectedOption) {
        if (selectedOption == "Manual" && manualUrlText.isNotBlank()) {
            manualUrlAvailability = null
            delay(300.milliseconds)
            manualUrlAvailability = checkAvailability(providerInfo.id, manualUrlText, mediaType)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configure ${providerInfo.displayName}") },
        text = {
            DialogBodyContent(
                displayName = providerInfo.displayName,
                selectedOption = selectedOption,
                availableUrls = availableUrls,
                urlAvailability = urlAvailability,
                manualUrlText = manualUrlText,
                manualUrlAvailability = manualUrlAvailability,
                onSelectOption = { selectedOption = it },
                onManualUrlChange = { manualUrlText = it }
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val finalUrl = if (selectedOption == "Manual") manualUrlText.trim().ifBlank { null } else selectedOption
                    onSave(finalUrl)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SettingsTorrentProviderHeader(
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    enabled: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onToggleExpand)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Torrent Providers", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 15.sp)
            Text(
                "Configure provider order, toggle enabled state, and customize base URLs per media type.",
                color = TextSubtle,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
        Icon(
            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = if (isExpanded) "Collapse" else "Expand",
            tint = TextSubtle,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
fun SettingsTorrentProviderContent(
    selectedMediaType: MediaType,
    onSelectMediaType: (MediaType) -> Unit,
    mergedConfigs: List<TorrentProviderConfig>,
    availabilityState: Map<String, Boolean?>,
    isDownloaderInstalled: Boolean,
    onReorder: (Int, Int) -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit,
    onOpenConfig: (TorrentProviderRegistry.ProviderInfo) -> Unit
) {
    Column {
        Spacer(modifier = Modifier.height(12.dp))
        MediaTypeTabRow(
            selectedMediaType = selectedMediaType,
            onSelectMediaType = onSelectMediaType,
            enabled = isDownloaderInstalled
        )
        Spacer(modifier = Modifier.height(8.dp))
        TorrentProviderList(
            mergedConfigs = mergedConfigs,
            availabilityState = availabilityState,
            isDownloaderInstalled = isDownloaderInstalled,
            onReorder = onReorder,
            onToggleEnabled = onToggleEnabled,
            onOpenConfig = onOpenConfig
        )
    }
}

@Composable
private fun rememberMergedConfigs(
    autoDownloadPrefs: AutoDownloadPreferences,
    selectedMediaType: MediaType
): List<TorrentProviderConfig> {
    val currentConfigs = when (selectedMediaType) {
        MediaType.TV -> autoDownloadPrefs.tvProviderConfigs
        MediaType.ANIME -> autoDownloadPrefs.animeProviderConfigs
        MediaType.MOVIE -> autoDownloadPrefs.movieProviderConfigs
    }
    val availableInfos = TorrentProviderRegistry.getAvailableProvidersForMediaType(selectedMediaType)
    val availableIds = remember(availableInfos) { availableInfos.map { it.id }.toSet() }

    return remember(currentConfigs, availableInfos) {
        val validCurrent = currentConfigs.filter { it.id in availableIds }
        val presentIds = validCurrent.map { it.id }.toSet()
        val missingConfigs = availableInfos
            .filter { it.id !in presentIds }
            .map { info -> TorrentProviderConfig(id = info.id, enabled = false) }

        validCurrent + missingConfigs
    }
}

@Composable
private fun rememberAvailabilityState(
    mergedConfigs: List<TorrentProviderConfig>,
    selectedMediaType: MediaType,
    checkAvailability: suspend (String, String?, MediaType?) -> Boolean
): Map<String, Boolean?> {
    var availabilityState by remember { mutableStateOf<Map<String, Boolean?>>(emptyMap()) }
    LaunchedEffect(mergedConfigs, selectedMediaType) {
        coroutineScope {
            mergedConfigs.filter { it.enabled }.forEach { config ->
                launch {
                    val result = checkAvailability(config.id, config.customBaseUrl, selectedMediaType)
                    availabilityState = availabilityState + (config.id to result)
                }
            }
        }
    }
    return availabilityState
}

@Composable
fun ProviderConfigDialogHost(
    editingProviderInfo: TorrentProviderRegistry.ProviderInfo?,
    mergedConfigs: List<TorrentProviderConfig>,
    mediaType: MediaType,
    checkAvailability: suspend (String, String?, MediaType?) -> Boolean,
    onSave: (String, String?) -> Unit,
    onDismiss: () -> Unit
) {
    editingProviderInfo?.let { providerInfo ->
        val activeConfig = mergedConfigs.find { it.id == providerInfo.id }
        ProviderConfigDialog(
            providerInfo = providerInfo,
            currentCustomBaseUrl = activeConfig?.customBaseUrl,
            mediaType = mediaType,
            checkAvailability = checkAvailability,
            onSave = { newUrl -> onSave(providerInfo.id, newUrl) },
            onDismiss = onDismiss
        )
    }
}

@Composable
fun SettingsTorrentProviderSection(
    autoDownloadPrefs: AutoDownloadPreferences,
    isDownloaderInstalled: Boolean,
    onUpdateProviderConfigs: (MediaType, List<TorrentProviderConfig>) -> Unit,
    onUpdateCustomBaseUrl: (String, String?) -> Unit,
    checkAvailability: suspend (String, String?, MediaType?) -> Boolean,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    var selectedMediaType by remember { mutableStateOf(MediaType.TV) }
    var editingProviderInfo by remember { mutableStateOf<TorrentProviderRegistry.ProviderInfo?>(null) }
    val mergedConfigs = rememberMergedConfigs(autoDownloadPrefs, selectedMediaType)
    val availabilityState = rememberAvailabilityState(mergedConfigs, selectedMediaType, checkAvailability)

    Column(modifier = modifier.fillMaxWidth()) {
        SettingsTorrentProviderHeader(
            isExpanded = isExpanded,
            onToggleExpand = { isExpanded = !isExpanded },
            enabled = isDownloaderInstalled
        )
        AnimatedVisibility(visible = isExpanded) {
            SettingsTorrentProviderContent(
                selectedMediaType = selectedMediaType,
                onSelectMediaType = { selectedMediaType = it },
                mergedConfigs = mergedConfigs,
                availabilityState = availabilityState,
                isDownloaderInstalled = isDownloaderInstalled,
                onReorder = { from, to ->
                    val list = mergedConfigs.toMutableList()
                    val item = list.removeAt(from)
                    list.add(to, item)
                    onUpdateProviderConfigs(selectedMediaType, list)
                },
                onToggleEnabled = { id, enabled ->
                    val list = mergedConfigs.map { if (it.id == id) it.copy(enabled = enabled) else it }
                    onUpdateProviderConfigs(selectedMediaType, list)
                },
                onOpenConfig = { editingProviderInfo = it }
            )
        }
    }

    ProviderConfigDialogHost(
        editingProviderInfo = editingProviderInfo,
        mergedConfigs = mergedConfigs,
        mediaType = selectedMediaType,
        checkAvailability = checkAvailability,
        onSave = { id, newUrl ->
            onUpdateCustomBaseUrl(id, newUrl)
            editingProviderInfo = null
        },
        onDismiss = { editingProviderInfo = null }
    )
}
