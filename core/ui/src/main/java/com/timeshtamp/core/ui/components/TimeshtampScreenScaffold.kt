package com.timeshtamp.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.timeshtamp.core.ui.TimeshtampDimens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeshtampScreenScaffold(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    topBar: @Composable (() -> Unit)? = null,
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    containerColor: Color = MaterialTheme.colorScheme.background,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        containerColor = containerColor,
        topBar = {
            when {
                topBar != null -> topBar()
                title != null -> TimeshtampTopAppBar(title = title, subtitle = subtitle)
            }
        },
        snackbarHost = snackbarHost,
        floatingActionButton = floatingActionButton,
        content = content,
    )
}

@Composable
fun TimeshtampScrollColumn(
    padding: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = TimeshtampDimens.screenHorizontal,
                vertical = TimeshtampDimens.screenVertical,
            ),
        verticalArrangement = Arrangement.spacedBy(TimeshtampDimens.sectionSpacing),
        content = content,
    )
}
