package com.nkds.hosikoouma.jasmine.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.nkds.hosikoouma.jasmine.R
import com.nkds.hosikoouma.jasmine.core.models.ProgressBarStyle
import com.nkds.hosikoouma.jasmine.core.utils.FormatUtils
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** The main player's seek control; other players retain their existing progress styles. */
@Composable
fun PlayerSeekBar(
    progress: Long,
    duration: Long,
    style: ProgressBarStyle,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val endValue = duration.coerceAtLeast(1L).toFloat()
    val sliderState = remember(duration) {
        SliderState(value = progress.toFloat().coerceIn(0f, endValue), trackRange = 0f..endValue)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isDragged by interactionSource.collectIsDraggedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val isInteracting = isDragged || isPressed
    val enabled = duration > 0L
    val seekDescription = stringResource(R.string.player_seek)

    // Playback updates must not pull the thumb away from the user's finger.
    LaunchedEffect(progress, duration) {
        if (!isInteracting) sliderState.value = progress.toFloat().coerceIn(0f, endValue)
    }

    val thumbHeight by animateDpAsState(
        targetValue = if (isInteracting) 36.dp else 28.dp,
        animationSpec = spring(dampingRatio = 0.8f),
        label = "seekThumbHeight"
    )
    val colors = SliderDefaults.colors(
        thumbColor = MaterialTheme.colorScheme.primary,
        activeTrackColor = MaterialTheme.colorScheme.primary,
        inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    )

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(24.dp)) {
            var bubbleWidth by remember { mutableIntStateOf(0) }
            androidx.compose.animation.AnimatedVisibility(
                visible = isInteracting,
                enter = fadeIn(tween(100)),
                exit = fadeOut(tween(100)),
                modifier = Modifier.offset {
                    val thumbInset = 3.dp.toPx()
                    val thumbCenter = thumbInset + (maxWidth.toPx() - thumbInset * 2) * (sliderState.value / endValue)
                    IntOffset(
                        x = (thumbCenter - bubbleWidth / 2f).roundToInt()
                            .coerceIn(0, (maxWidth.roundToPx() - bubbleWidth).coerceAtLeast(0)),
                        y = 0
                    )
                }
            ) {
                Surface(
                    modifier = Modifier.onSizeChanged { bubbleWidth = it.width },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface
                ) {
                    Text(
                        text = FormatUtils.formatTime(sliderState.value.toLong()),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            }
        }

        Slider(
            state = sliderState,
            onValueChange = { sliderState.value = it },
            onValueChangeFinished = { onSeek(sliderState.value.toLong().coerceIn(0L, duration.coerceAtLeast(0L))) },
            interactionSource = interactionSource,
            enabled = enabled,
            colors = colors,
            modifier = Modifier.fillMaxWidth().height(48.dp).semantics { contentDescription = seekDescription },
            thumb = {
                Box(
                    Modifier.size(width = 6.dp, height = thumbHeight)
                        .background(
                            color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                            shape = CircleShape
                        )
                )
            },
            track = { state ->
                if (style == ProgressBarStyle.STANDARD || style == ProgressBarStyle.SOLID) {
                    SliderDefaults.Track(
                        sliderState = state,
                        modifier = Modifier.height(if (style == ProgressBarStyle.SOLID) 16.dp else 12.dp),
                        enabled = enabled,
                        colors = colors,
                        thumbTrackGapSize = 6.dp,
                        trackInsideCornerSize = 4.dp
                    )
                } else {
                    PlayerSeekTrack(
                        fraction = state.value / endValue,
                        style = style,
                        isPlaying = isPlaying && enabled,
                        enabled = enabled
                    )
                }
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                FormatUtils.formatTime(sliderState.value.toLong()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                FormatUtils.formatTime(duration.coerceAtLeast(0L)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayerSeekTrack(
    fraction: Float,
    style: ProgressBarStyle,
    isPlaying: Boolean,
    enabled: Boolean
) {
    val activeColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    val inactiveColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    if (style == ProgressBarStyle.WAVE) {
        var waveIsMoving by remember { mutableStateOf(isPlaying) }
        val density = LocalDensity.current
        val waveStroke = remember(density) {
            with(density) { Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round) }
        }
        val trackStroke = remember(density) {
            with(density) { Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round) }
        }
        LaunchedEffect(isPlaying) {
            if (isPlaying) {
                waveIsMoving = true
            } else {
                // Let the native amplitude animation flatten the wave before stopping its phase.
                delay(500)
                waveIsMoving = false
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth().height(28.dp),
            contentAlignment = Alignment.Center
        ) {
            LinearWavyProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    // Slider supplies the seek semantics; the track is only its visual content.
                    .clearAndSetSemantics { }
                    .drawWithContent {
                        val thumbX = size.width * if (isRtl) 1f - fraction else fraction
                        val gap = 6.dp.toPx()
                        val beforeThumb = (thumbX - gap).coerceIn(0f, size.width)
                        val afterThumb = (thumbX + gap).coerceIn(0f, size.width)
                        if (beforeThumb > 0f) {
                            clipRect(right = beforeThumb) { this@drawWithContent.drawContent() }
                        }
                        if (afterThumb < size.width) {
                            clipRect(left = afterThumb) { this@drawWithContent.drawContent() }
                        }
                    },
                color = activeColor,
                trackColor = inactiveColor,
                stroke = waveStroke,
                trackStroke = trackStroke,
                gapSize = 6.dp,
                amplitude = { if (isPlaying) 1f else 0f },
                waveSpeed = if (waveIsMoving) WavyProgressIndicatorDefaults.LinearDeterminateWavelength else 0.dp
            )
        }
        return
    }

    Canvas(modifier = Modifier.fillMaxWidth().height(28.dp)) {
        scale(scaleX = if (isRtl) -1f else 1f, scaleY = 1f) {
            val centerY = size.height / 2
            val start = 6.dp.toPx()
            val end = (size.width - start).coerceAtLeast(start)
            val thumbX = size.width * fraction.coerceIn(0f, 1f)
            val activeEnd = (thumbX - 8.dp.toPx()).coerceAtMost(end)
            val inactiveStart = (thumbX + 8.dp.toPx()).coerceIn(start, end)

            if (style == ProgressBarStyle.DOTTED) {
                val spacing = 12.dp.toPx()
                val count = ((end - start) / spacing).toInt()
                for (index in 0..count) {
                    val x = start + index * spacing
                    if (x <= activeEnd || x >= inactiveStart) {
                        drawCircle(
                            color = if (x <= activeEnd) activeColor else inactiveColor,
                            radius = 3.dp.toPx(),
                            center = Offset(x, centerY)
                        )
                    }
                }
            } else {
                if (inactiveStart < end) {
                    drawLine(inactiveColor, Offset(inactiveStart, centerY), Offset(end, centerY), 8.dp.toPx(), StrokeCap.Round)
                }
                if (activeEnd > start) {
                    drawLine(activeColor.copy(alpha = 0.12f), Offset(start, centerY), Offset(activeEnd, centerY), 16.dp.toPx(), StrokeCap.Round)
                    drawLine(activeColor.copy(alpha = 0.22f), Offset(start, centerY), Offset(activeEnd, centerY), 10.dp.toPx(), StrokeCap.Round)
                    drawLine(activeColor, Offset(start, centerY), Offset(activeEnd, centerY), 4.dp.toPx(), StrokeCap.Round)
                }
            }
        }
    }
}
