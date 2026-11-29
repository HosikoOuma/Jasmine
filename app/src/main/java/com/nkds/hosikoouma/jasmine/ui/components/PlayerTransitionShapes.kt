package com.nkds.hosikoouma.jasmine.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

internal fun playerContainerShape(collapseProgress: Float) = RoundedCornerShape(
    topStart = 32.dp - 16.dp * collapseProgress,
    topEnd = 32.dp - 16.dp * collapseProgress,
    bottomStart = 16.dp * collapseProgress,
    bottomEnd = 16.dp * collapseProgress
)

/** Reads animated state when the shared overlay draws its clip, outside composition. */
internal class PlayerOverlayShape(private val shape: () -> Shape) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        shape().createOutline(size, layoutDirection, density)
}
