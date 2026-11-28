package com.nkds.hosikoouma.jasmine.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier
) {
    val fraction = state.distanceFraction.coerceIn(0f, 1f)
    val progress = if (isRefreshing) 1f else fraction
    
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        if (progress > 0f) {
            LoadingIndicator(
                modifier = Modifier
                    .size(40.dp)
                    .graphicsLayer {
                        val scale = 0.8f + (progress * 0.2f)
                        scaleX = scale
                        scaleY = scale
                        alpha = progress
                    },
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

