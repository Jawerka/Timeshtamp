package com.timeshtamp.feature.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.timeshtamp.core.domain.StampAppearance
import com.timeshtamp.core.domain.StampLayoutLimits
import com.timeshtamp.core.ui.TimeshtampDimens
import kotlin.math.roundToInt

@Composable
fun StampPositionSection(
    appearance: StampAppearance,
    onAppearanceChange: (StampAppearance) -> Unit,
    modifier: Modifier = Modifier,
    showSectionTitle: Boolean = true,
) {
    val rightLabel = (appearance.insetRightPercent * 100f).roundToInt()
    val bottomLabel = (appearance.insetBottomPercent * 100f).roundToInt()

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(TimeshtampDimens.sectionInnerSpacing),
    ) {
        if (showSectionTitle) {
            Text("Расположение", style = MaterialTheme.typography.titleMedium)
        }
        Text("От правого края: $rightLabel%", style = MaterialTheme.typography.labelLarge)
        Slider(
            value = appearance.insetRightPercent,
            onValueChange = { value ->
                onAppearanceChange(
                    appearance.copy(
                        insetRightPercent = value.coerceIn(
                            StampLayoutLimits.INSET_MIN,
                            StampLayoutLimits.INSET_MAX,
                        ),
                    ),
                )
            },
            valueRange = StampLayoutLimits.INSET_MIN..StampLayoutLimits.INSET_MAX,
            modifier = Modifier.fillMaxWidth(),
        )
        Text("От нижнего края: $bottomLabel%", style = MaterialTheme.typography.labelLarge)
        Slider(
            value = appearance.insetBottomPercent,
            onValueChange = { value ->
                onAppearanceChange(
                    appearance.copy(
                        insetBottomPercent = value.coerceIn(
                            StampLayoutLimits.INSET_MIN,
                            StampLayoutLimits.INSET_MAX,
                        ),
                    ),
                )
            },
            valueRange = StampLayoutLimits.INSET_MIN..StampLayoutLimits.INSET_MAX,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
