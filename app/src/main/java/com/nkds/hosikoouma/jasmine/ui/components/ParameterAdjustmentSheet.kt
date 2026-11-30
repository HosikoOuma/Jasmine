package com.nkds.hosikoouma.jasmine.ui.components

import android.os.Vibrator
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nkds.hosikoouma.jasmine.R
import com.nkds.hosikoouma.jasmine.core.utils.PlaybackAdjustment
import com.nkds.hosikoouma.jasmine.core.utils.VibrationUtils
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParameterAdjustmentSheet(
    title: String,
    value: Float,
    icon: ImageVector,
    onValueChange: (Float) -> Unit,
    onDismiss: () -> Unit,
    valueFormatter: (Float) -> String
) {
    val context = LocalContext.current
    val vibrator = remember(context) { context.getSystemService(Vibrator::class.java) }
    val currentValue = PlaybackAdjustment.snap(value)
    var showValueInput by remember { mutableStateOf(false) }

    fun changeValue(newValue: Float) {
        val adjustedValue = PlaybackAdjustment.snap(newValue)
        if (adjustedValue != currentValue) {
            VibrationUtils.tickVibrate(vibrator)
            onValueChange(adjustedValue)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = valueFormatter(currentValue),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold
                )
                IconButton(onClick = { showValueInput = true }) {
                    Icon(Icons.Rounded.Edit, stringResource(R.string.playback_enter_value))
                }
            }
            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = { changeValue(currentValue - PlaybackAdjustment.STEP) },
                    enabled = currentValue > PlaybackAdjustment.MIN
                ) {
                    Icon(Icons.Rounded.Remove, stringResource(R.string.playback_decrease_value))
                }
                Slider(
                    value = currentValue,
                    onValueChange = {
                        val adjustedValue = PlaybackAdjustment.snap(it)
                        if (adjustedValue != currentValue) onValueChange(adjustedValue)
                    },
                    onValueChangeFinished = { VibrationUtils.tickVibrate(vibrator) },
                    valueRange = PlaybackAdjustment.range,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                )
                FilledTonalIconButton(
                    onClick = { changeValue(currentValue + PlaybackAdjustment.STEP) },
                    enabled = currentValue < PlaybackAdjustment.MAX
                ) {
                    Icon(Icons.Rounded.Add, stringResource(R.string.playback_increase_value))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(valueFormatter(PlaybackAdjustment.MIN), style = MaterialTheme.typography.bodySmall)
                Text(valueFormatter(PlaybackAdjustment.MAX), style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlaybackAdjustment.presets.forEach { preset ->
                    FilterChip(
                        selected = abs(currentValue - preset) < PlaybackAdjustment.STEP / 2,
                        onClick = { changeValue(preset) },
                        label = { Text(valueFormatter(preset)) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
            Spacer(Modifier.height(24.dp))

            Button(
                onClick = { changeValue(PlaybackAdjustment.DEFAULT) },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                Text(stringResource(R.string.reset_to_default), fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showValueInput) {
        ParameterValueDialog(
            title = title,
            value = currentValue,
            onConfirm = { changeValue(it); showValueInput = false },
            onDismiss = { showValueInput = false }
        )
    }
}

@Composable
private fun ParameterValueDialog(
    title: String,
    value: Float,
    onConfirm: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf("%.2f".format(value)) }
    val parsedValue = PlaybackAdjustment.parse(input)
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                label = { Text(stringResource(R.string.playback_enter_value)) },
                supportingText = {
                    Text(
                        stringResource(
                            R.string.playback_value_range,
                            "%.2f".format(PlaybackAdjustment.MIN),
                            "%.2f".format(PlaybackAdjustment.MAX)
                        )
                    )
                },
                isError = parsedValue == null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { parsedValue?.let(onConfirm) })
            )
        },
        confirmButton = {
            TextButton(
                onClick = { parsedValue?.let(onConfirm) },
                enabled = parsedValue != null
            ) {
                Text(stringResource(R.string.apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
