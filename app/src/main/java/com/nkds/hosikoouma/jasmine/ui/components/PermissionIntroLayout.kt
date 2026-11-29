package com.nkds.hosikoouma.jasmine.ui.components

import android.animation.ValueAnimator
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.delay

@Composable
internal fun PermissionIntroLayout(
    appName: String,
    introFinished: Boolean,
    onIntroFinished: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val initialProgress = if (introFinished) 1f else 0f
    val letterAlpha = remember { Animatable(initialProgress) }
    val collapseProgress = remember { Animatable(initialProgress) }
    val nameProgress = remember { Animatable(initialProgress) }
    val contentProgress = remember { Animatable(initialProgress) }
    var contentVisible by remember { mutableStateOf(introFinished) }
    val currentOnIntroFinished by rememberUpdatedState(onIntroFinished)

    LaunchedEffect(Unit) {
        if (introFinished) return@LaunchedEffect

        if (ValueAnimator.areAnimatorsEnabled()) {
            letterAlpha.animateTo(1f, tween(300))
            delay(2_000)
            collapseProgress.animateTo(1f, tween(1_000, easing = FastOutSlowInEasing))
            nameProgress.animateTo(1f, tween(650, easing = LinearOutSlowInEasing))
        } else {
            letterAlpha.snapTo(1f)
            collapseProgress.snapTo(1f)
            nameProgress.snapTo(1f)
        }

        contentVisible = true
        contentProgress.animateTo(1f, tween(450, easing = LinearOutSlowInEasing))
        currentOnIntroFinished()
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize().safeDrawingPadding()) {
        val density = LocalDensity.current
        val padding = 32.dp
        val paddingPx = with(density) { padding.toPx() }
        val viewportWidth = constraints.maxWidth.toFloat()
        val viewportHeight = constraints.maxHeight.toFloat()
        val textMeasurer = rememberTextMeasurer()
        val baseStyle = MaterialTheme.typography.displaySmall.copy(
            fontWeight = FontWeight.Black,
            letterSpacing = 0.sp,
            textDirection = TextDirection.Ltr,
            textMotion = TextMotion.Animated
        )
        val naturalTitle = textMeasurer.measure(appName, style = baseStyle, softWrap = false)
        val titleScale = minOf(
            1f,
            (viewportWidth - paddingPx * 2).coerceAtLeast(1f) /
                naturalTitle.size.width.coerceAtLeast(1)
        )
        val titleStyle = baseStyle.copy(
            fontSize = with(density) { (baseStyle.fontSize.toPx() * titleScale).toSp() }
        )
        val titleLayout = textMeasurer.measure(appName, style = titleStyle, softWrap = false)
        val firstLetter = titleLayout.getBoundingBox(0)
        val typeface = LocalFontFamilyResolver.current.resolve(
            fontFamily = titleStyle.fontFamily,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Normal,
            fontSynthesis = FontSynthesis.All
        ).value as Typeface
        val fontSizePx = with(density) { titleStyle.fontSize.toPx() }
        val letterInk = remember(typeface, fontSizePx) {
            Rect().also { bounds ->
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.typeface = typeface
                    textSize = fontSizePx
                }.getTextBounds("J", 0, 1, bounds)
            }
        }

        // Fit the actual glyph, excluding the font's empty ascent/descent space.
        val largeScale = minOf(
            viewportWidth / letterInk.width().coerceAtLeast(1),
            viewportHeight / letterInk.height().coerceAtLeast(1)
        )
        val largeX = viewportWidth - letterInk.right * largeScale - paddingPx
        val largeY = (viewportHeight - letterInk.height() * largeScale) / 2 -
            (titleLayout.firstBaseline + letterInk.top) * largeScale - paddingPx

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState(), enabled = introFinished)
                .padding(padding)
        ) {
            Text(
                text = appName,
                style = titleStyle,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .semantics { heading() }
                    .graphicsLayer {
                        alpha = letterAlpha.value
                        transformOrigin = TransformOrigin(0f, 0f)
                        val scale = lerp(largeScale, 1f, collapseProgress.value)
                        scaleX = scale
                        scaleY = scale
                        translationX = lerp(largeX, 0f, collapseProgress.value)
                        translationY = lerp(largeY, 0f, collapseProgress.value)
                    }
                    .drawWithContent {
                        clipRect(right = lerp(firstLetter.right, size.width, nameProgress.value)) {
                            this@drawWithContent.drawContent()
                        }
                    }
            )

            if (contentVisible) {
                Spacer(Modifier.height(48.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = contentProgress.value
                            translationY = (1f - contentProgress.value) * 24.dp.toPx()
                        },
                    content = content
                )
            }
        }
    }
}
