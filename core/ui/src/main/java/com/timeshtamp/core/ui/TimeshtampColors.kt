package com.timeshtamp.core.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object TimeshtampColors {
    val mediaScrim: Color @Composable get() = Color.Black.copy(alpha = 0.72f)
    val mediaOnScrim: Color @Composable get() = Color.White
    val mediaScrimLight: Color @Composable get() = Color.Black.copy(alpha = 0.28f)
    val successCapture: Color @Composable get() = Color(0xFF2E7D32)
    val onMediaSurface: Color @Composable get() = Color.White
    val cameraScaffold: Color @Composable get() = Color.Black
    val wheelSelectionBand: Color
        @Composable get() = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
}
