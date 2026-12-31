package com.felixbrucker.simklcalendar.ui.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.felixbrucker.simklcalendar.data.database.entities.AnimeType
import com.felixbrucker.simklcalendar.ui.theme.*

@Composable
fun FilterRowTriStateItems(
    title: String,
    availableItems: List<String>,
    includedItems: Set<String>,
    excludedItems: Set<String>,
    onCycleItem: (String) -> Unit,
    columns: Int
) {
    if (availableItems.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        val rows = remember(availableItems, columns) { availableItems.chunked(columns) }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            rows.forEach { rowItems ->
                TriStateItemRow(
                    rowItems = rowItems,
                    columnCount = columns,
                    includedItems = includedItems,
                    excludedItems = excludedItems,
                    onCycleItem = onCycleItem
                )
            }
        }
    }
}

@Composable
fun FilterRowGenres(
    availableGenres: List<String>,
    includedGenres: Set<String>,
    excludedGenres: Set<String>,
    onCycleGenre: (String) -> Unit
) {
    FilterRowTriStateItems(
        title = "Genres",
        availableItems = availableGenres,
        includedItems = includedGenres,
        excludedItems = excludedGenres,
        onCycleItem = onCycleGenre,
        columns = 2
    )
}

@Composable
private fun TriStateItemRow(
    rowItems: List<String>,
    columnCount: Int,
    includedItems: Set<String>,
    excludedItems: Set<String>,
    onCycleItem: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rowItems.forEach { item ->
            val state = when (item) {
                in includedItems -> ToggleableState.On
                in excludedItems -> ToggleableState.Indeterminate
                else -> ToggleableState.Off
            }
            TriStateFilterItem(
                label = item,
                state = state,
                onToggle = { onCycleItem(item) },
                modifier = Modifier.weight(1f)
            )
        }
        val emptySlots = columnCount - rowItems.size
        if (emptySlots > 0) {
            Spacer(modifier = Modifier.weight(emptySlots.toFloat()))
        }
    }
}

@Composable
fun TriStateFilterItem(
    label: String,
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
            text = label,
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
fun FilterRowMinRating(
    minRating: Float,
    onMinRatingChanged: (Float) -> Unit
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
            onValueChangeFinished = { onMinRatingChanged(sliderValue) },
            colors = SliderDefaults.colors(thumbColor = PurpleLight, activeTrackColor = PurpleLight)
        )
    }
}

@Composable
fun FilterRowMinYear(
    minYear: Int,
    minYearBound: Int,
    maxYearBound: Int,
    onMinYearChanged: (Int) -> Unit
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
            onValueChangeFinished = { onMinYearChanged(sliderVal.toInt()) },
            colors = SliderDefaults.colors(thumbColor = PurpleLight, activeTrackColor = PurpleLight)
        )
    }
}

@Composable
fun FilterRowYearRange(
    minYear: Int,
    maxYear: Int,
    minYearBound: Int,
    maxYearBound: Int,
    onYearRangeChanged: (Int, Int) -> Unit
) {
    val effectiveMin = minOf(minYearBound, maxYearBound)
    val effectiveMax = maxOf(minYearBound, maxYearBound)
    val currentMin = if (minYear <= 0) effectiveMin else minYear.coerceIn(effectiveMin, effectiveMax)
    val currentMax = if (maxYear <= 0) effectiveMax else maxYear.coerceIn(effectiveMin, effectiveMax)

    val steps = (effectiveMax - effectiveMin - 1).coerceAtLeast(0)
    val actualSteps = if (steps > 100) 0 else steps
    val trackRange = effectiveMin.toFloat()..effectiveMax.toFloat()

    val rangeSliderState = key(currentMin, currentMax, effectiveMin, effectiveMax, actualSteps) {
        rememberRangeSliderState(
            startValue = currentMin.toFloat(),
            endValue = currentMax.toFloat(),
            steps = actualSteps,
            trackRange = trackRange
        )
    }

    val rangeText = rememberYearRangeText(
        start = rangeSliderState.startValue,
        end = rangeSliderState.endValue,
        minYear = minYear,
        maxYear = maxYear,
        effectiveMin = effectiveMin,
        effectiveMax = effectiveMax
    )

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        YearRangeHeader(rangeText = rangeText)
        RangeSlider(
            state = rangeSliderState,
            onValueChange = { range ->
                rangeSliderState.startValue = range.start
                rangeSliderState.endValue = range.endInclusive
            },
            onValueChangeFinished = {
                val startVal = rangeSliderState.startValue
                val endVal = rangeSliderState.endValue
                val newMin = if (startVal <= effectiveMin.toFloat()) 0 else startVal.toInt()
                val newMax = if (endVal >= effectiveMax.toFloat()) 0 else endVal.toInt()
                onYearRangeChanged(newMin, newMax)
            },
            colors = SliderDefaults.colors(
                thumbColor = PurpleLight,
                activeTrackColor = PurpleLight,
                inactiveTrackColor = TextGrey
            )
        )
    }
}

@Composable
private fun rememberYearRangeText(
    start: Float,
    end: Float,
    minYear: Int,
    maxYear: Int,
    effectiveMin: Int,
    effectiveMax: Int
): String = remember(start, end, minYear, maxYear, effectiveMin, effectiveMax) {
    val minStr = if (start <= effectiveMin.toFloat() && minYear <= 0) "Any" else start.toInt().toString()
    val maxStr = if (end >= effectiveMax.toFloat() && maxYear <= 0) "Any" else end.toInt().toString()
    if (minStr == "Any" && maxStr == "Any") "Any" else "$minStr – $maxStr"
}

@Composable
private fun YearRangeHeader(rangeText: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Release Year Range", color = TextPrimary, fontSize = 14.sp)
        Text(text = rangeText, color = PurpleLight, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun FilterRowHasDvd(
    hasDvd: Boolean,
    onHasDvdToggled: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onHasDvdToggled),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Has DVD / Digital Release", color = TextPrimary, fontSize = 14.sp)
        Checkbox(
            checked = hasDvd,
            onCheckedChange = { onHasDvdToggled() }
        )
    }
}

@Composable
fun FilterRowIncludeIgnored(
    includeIgnored: Boolean,
    onIncludeIgnoredToggled: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onIncludeIgnoredToggled),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Include ignored items", color = TextPrimary, fontSize = 14.sp)
        Checkbox(
            checked = includeIgnored,
            onCheckedChange = { onIncludeIgnoredToggled() }
        )
    }
}

@Composable
fun FilterRowAnimeTypes(
    selectedAnimeTypes: Set<AnimeType>,
    onToggleAnimeType: (AnimeType) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val allTypes = remember { AnimeType.entries.filter { it != AnimeType.UNKNOWN } }
    val isAllSelected = selectedAnimeTypes.containsAll(allTypes)
    val labelText = rememberAnimeTypesLabel(selectedAnimeTypes, isAllSelected)
    val textFieldState = rememberTextFieldState(labelText)

    LaunchedEffect(labelText) {
        textFieldState.setTextAndPlaceCursorAtEnd(labelText)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Anime Types",
            color = TextPrimary,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it }
        ) {
            CustomOutlinedTextField(
                state = textFieldState,
                readOnly = true,
                modifier = Modifier
                    .widthIn(max = 170.dp)
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OutlineVariant,
                    unfocusedBorderColor = OutlineVariant,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = SurfaceContainer,
                    unfocusedContainerColor = SurfaceContainer
                ),
                shape = RoundedCornerShape(8.dp),
                textStyle = LocalTextStyle.current.copy(fontSize = 13.sp),
                contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 0.dp, bottom = 0.dp),
                minHeight = 36.dp,
                minWidth = 70.dp,
                focusedBorderThickness = 1.dp,
                unfocusedBorderThickness = 1.dp
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(SurfaceContainer)
            ) {
                allTypes.forEach { type ->
                    val isChecked = type in selectedAnimeTypes
                    DropdownMenuItem(
                        text = { Text(type.displayName, color = TextPrimary) },
                        leadingIcon = {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = null
                            )
                        },
                        onClick = { onToggleAnimeType(type) }
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberAnimeTypesLabel(
    selectedAnimeTypes: Set<AnimeType>,
    isAllSelected: Boolean
): String = remember(selectedAnimeTypes, isAllSelected) {
    when {
        selectedAnimeTypes.isEmpty() -> "None selected"
        isAllSelected -> "All Types (${selectedAnimeTypes.size})"
        selectedAnimeTypes.size == 1 -> selectedAnimeTypes.first().displayName
        else -> "${selectedAnimeTypes.size} Types Selected"
    }
}
