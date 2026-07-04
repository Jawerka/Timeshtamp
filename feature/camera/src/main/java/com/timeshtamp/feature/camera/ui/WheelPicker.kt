package com.timeshtamp.feature.camera.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

private val WheelItemHeight = 48.dp
private const val WheelVisibleItems = 5

private suspend fun androidx.compose.foundation.lazy.LazyListState.scrollItemToCenter(
    listIndex: Int,
    itemHeightPx: Int,
) {
    val viewportHeight = layoutInfo.viewportSize.height
    val centerOffset = (viewportHeight - itemHeightPx) / 2
    scrollToItem(listIndex, scrollOffset = -centerOffset)
}

private fun centeredDataIndex(
    listState: androidx.compose.foundation.lazy.LazyListState,
    paddingCount: Int,
    itemCount: Int,
    fallback: Int,
): Int {
    val info = listState.layoutInfo
    if (info.visibleItemsInfo.isEmpty() || itemCount == 0) return fallback
    val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2
    return WheelPickerMath.centeredDataIndex(
        visibleItemIndices = info.visibleItemsInfo.map { it.index },
        visibleItemCenterOffsets = info.visibleItemsInfo.map { it.offset + it.size / 2 },
        viewportCenter = viewportCenter,
        paddingCount = paddingCount,
        itemCount = itemCount,
        fallback = fallback,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WheelPicker(
    items: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    val density = LocalDensity.current
    val itemHeightPx = with(density) { WheelItemHeight.roundToPx() }
    val paddingCount = WheelVisibleItems / 2
    val safeIndex = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val listIndex = safeIndex + paddingCount

    val listState = rememberLazyListState()
    var centeredIndex by remember { mutableIntStateOf(safeIndex) }
    val snapLayoutInfoProvider = remember(listState) {
        SnapLayoutInfoProvider(
            lazyListState = listState,
            positionInLayout = { layoutSize, itemSize, _, _, _ ->
                (layoutSize - itemSize) / 2
            },
        )
    }
    val flingBehavior = rememberSnapFlingBehavior(snapLayoutInfoProvider)

    LaunchedEffect(safeIndex, items.size) {
        if (listState.isScrollInProgress) return@LaunchedEffect
        listState.scrollItemToCenter(listIndex, itemHeightPx)
        centeredIndex = safeIndex
    }

    LaunchedEffect(listState, items.size) {
        snapshotFlow {
            centeredDataIndex(listState, paddingCount, items.size, centeredIndex) to
                listState.isScrollInProgress
        }
            .distinctUntilChanged()
            .collect { (index, inProgress) ->
                centeredIndex = index
                if (!inProgress) {
                    onSelected(index)
                }
            }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        label?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        BoxWithConstraints(
            modifier = Modifier
                .height(WheelItemHeight * WheelVisibleItems)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        ) {
            val wheelHeightPx = with(density) { maxHeight.roundToPx() }
            val fadeColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
            LazyColumn(
                state = listState,
                flingBehavior = flingBehavior,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithContent {
                        drawContent()
                        val bandTop = (wheelHeightPx - itemHeightPx) / 2f
                        drawRect(
                            color = Color.White.copy(alpha = 0.08f),
                            topLeft = androidx.compose.ui.geometry.Offset(0f, bandTop),
                            size = androidx.compose.ui.geometry.Size(size.width, itemHeightPx.toFloat()),
                        )
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to fadeColor,
                                0.22f to Color.Transparent,
                                0.78f to Color.Transparent,
                                1f to fadeColor,
                            ),
                        )
                    },
            ) {
                items(paddingCount) {
                    Box(modifier = Modifier.height(WheelItemHeight))
                }
                items(items.size) { index ->
                    val distance = abs(index - centeredIndex)
                    val scale = when (distance) {
                        0 -> 1.12f
                        1 -> 0.92f
                        else -> 0.78f
                    }
                    val alpha = when (distance) {
                        0 -> 1f
                        1 -> 0.65f
                        else -> 0.35f
                    }
                    Box(
                        modifier = Modifier
                            .height(WheelItemHeight)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = items[index],
                            modifier = Modifier.graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                this.alpha = alpha
                            },
                            textAlign = TextAlign.Center,
                            fontSize = if (distance == 0) 24.sp else 18.sp,
                            fontWeight = if (distance == 0) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (distance == 0) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
                items(paddingCount) {
                    Box(modifier = Modifier.height(WheelItemHeight))
                }
            }
        }
    }
}

@Composable
fun TimeWheelSheet(
    hour: Int,
    minute: Int,
    second: Int,
    onConfirm: (Int, Int, Int) -> Unit,
) {
    var h by remember(hour, minute, second) { mutableIntStateOf(hour) }
    var m by remember(hour, minute, second) { mutableIntStateOf(minute) }
    var s by remember(hour, minute, second) { mutableIntStateOf(second) }

    Column(modifier = Modifier.padding(bottom = 24.dp)) {
        Text(
            text = "Время",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
        ) {
            WheelPicker(
                items = (0..23).map { "%02d".format(it) },
                selectedIndex = hour,
                onSelected = { h = it },
                label = "час",
                modifier = Modifier.weight(1f),
            )
            WheelPicker(
                items = (0..59).map { "%02d".format(it) },
                selectedIndex = minute,
                onSelected = { m = it },
                label = "мин",
                modifier = Modifier.weight(1f),
            )
            WheelPicker(
                items = (0..59).map { "%02d".format(it) },
                selectedIndex = second,
                onSelected = { s = it },
                label = "сек",
                modifier = Modifier.weight(1f),
            )
        }
        Button(
            onClick = { onConfirm(h, m, s) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Text("Готово")
        }
    }
}

@Composable
fun DateWheelSheet(
    day: Int,
    month: Int,
    year: Int,
    onConfirm: (Int, Int, Int) -> Unit,
) {
    val currentYear = remember { LocalDate.now().year }
    val years = remember { (currentYear - 10..currentYear + 10).toList() }
    val initialMonthIndex = remember(month) { (month - 1).coerceIn(0, 11) }
    val initialYearIndex = remember(year) {
        years.indexOf(year).takeIf { it >= 0 } ?: years.indexOf(currentYear)
    }
    var mo by remember(month, year) { mutableIntStateOf(initialMonthIndex) }
    var y by remember(month, year) { mutableIntStateOf(initialYearIndex) }
    val daysInMonth = remember(mo, y) {
        YearMonth.of(years[y], mo + 1).lengthOfMonth()
    }
    val dayItems = remember(daysInMonth) { (1..daysInMonth).map { "%02d".format(it) } }
    val initialDayIndex = remember(day, daysInMonth) {
        (day - 1).coerceIn(0, daysInMonth - 1)
    }
    var d by remember(day, daysInMonth) { mutableIntStateOf(initialDayIndex) }

    LaunchedEffect(daysInMonth) {
        if (d >= daysInMonth) d = daysInMonth - 1
    }

    Column(modifier = Modifier.padding(bottom = 24.dp)) {
        Text(
            text = "Дата",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
        ) {
            WheelPicker(
                items = dayItems,
                selectedIndex = d.coerceIn(0, (dayItems.size - 1).coerceAtLeast(0)),
                onSelected = { d = it },
                label = "день",
                modifier = Modifier.weight(1f),
            )
            WheelPicker(
                items = (1..12).map { "%02d".format(it) },
                selectedIndex = initialMonthIndex,
                onSelected = { mo = it },
                label = "мес",
                modifier = Modifier.weight(1f),
            )
            WheelPicker(
                items = years.map { it.toString() },
                selectedIndex = initialYearIndex,
                onSelected = { y = it },
                label = "год",
                modifier = Modifier.weight(1f),
            )
        }
        Button(
            onClick = { onConfirm(d + 1, mo + 1, years[y]) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Text("Готово")
        }
    }
}
