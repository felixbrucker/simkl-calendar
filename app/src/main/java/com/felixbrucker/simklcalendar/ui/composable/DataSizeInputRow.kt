package com.felixbrucker.simklcalendar.ui.composable

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.felixbrucker.simklcalendar.data.model.SizeUnit
import com.felixbrucker.simklcalendar.ui.theme.TextPrimary
import com.felixbrucker.simklcalendar.ui.theme.TextSubtle

@Composable
fun DataSizeTrailingUnitDropdown(
    unit: SizeUnit,
    onUnitSelected: (SizeUnit) -> Unit,
    enabled: Boolean
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable(enabled = enabled) { expanded = true }
                .padding(end = 8.dp)
        ) {
            Text(text = unit.symbol, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp), tint = TextSubtle)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SizeUnit.entries.forEach { sizeUnit ->
                DropdownMenuItem(
                    text = { Text(sizeUnit.symbol, fontSize = 14.sp) },
                    onClick = {
                        expanded = false
                        onUnitSelected(sizeUnit)
                    }
                )
            }
        }
    }
}

@Composable
fun SingleDataSizeInput(
    textValue: String,
    unit: SizeUnit,
    onTextChange: (String) -> Unit,
    onUnitSelected: (SizeUnit) -> Unit,
    enabled: Boolean,
) {
    val focusManager = LocalFocusManager.current
    val textFieldState = rememberTextFieldState(initialText = textValue)
    val currentTextValue by rememberUpdatedState(textValue)
    val currentOnTextChange by rememberUpdatedState(onTextChange)

    LaunchedEffect(textValue) {
        if (textFieldState.text.toString() != textValue) {
            textFieldState.setTextAndPlaceCursorAtEnd(textValue)
        }
    }

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }
            .collect { newText ->
                if (newText != currentTextValue) {
                    currentOnTextChange(newText)
                }
            }
    }

    Box(modifier = Modifier.wrapContentWidth()) {
        CustomOutlinedTextField(
            state = textFieldState,
            enabled = enabled,
            lineLimits = TextFieldLineLimits.SingleLine,
            contentPadding = PaddingValues(start = 14.dp, top = 0.dp, end = 14.dp, bottom = 0.dp),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done,
            ),
            onKeyboardAction = KeyboardActionHandler {
                focusManager.clearFocus()
            },
            trailingIcon = {
                DataSizeTrailingUnitDropdown(
                    unit = unit,
                    onUnitSelected = onUnitSelected,
                    enabled = enabled,
                )
            },
            minHeight = 16.dp,
            minWidth = 104.dp,
        )
    }
}

@Composable
fun DataSizeInputRow(
    label: String,
    subtitle: String,
    value: Double,
    unit: SizeUnit,
    onValueUnitChange: (Double, SizeUnit) -> Unit,
    enabled: Boolean
) {
    val formatted = remember(value) { if (value % 1.0 == 0.0) value.toLong().toString() else value.toString() }
    var textState by remember(formatted) { mutableStateOf(formatted) }

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = label, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = TextSubtle, fontSize = 11.sp, lineHeight = 14.sp)
        }
        SingleDataSizeInput(
            textValue = textState,
            unit = unit,
            onTextChange = { newText ->
                textState = newText
                newText.toDoubleOrNull()?.takeIf { it >= 0 }?.let { onValueUnitChange(it, unit) }
            },
            onUnitSelected = { newUnit ->
                val curVal = textState.toDoubleOrNull() ?: value
                onValueUnitChange(curVal, newUnit)
            },
            enabled = enabled
        )
    }
}
