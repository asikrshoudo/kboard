package com.kboard.thekami.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import com.kboard.thekami.R
import com.kboard.thekami.data.settings.ThemeMode

private const val SWATCH_ROWS = 3
private const val SWATCH_COLUMNS = 7
private const val KEY_FILL = 0.62f
private const val HALF = 0.5f
private const val OPTIONS_PER_ROW = 2

private class SwatchPalette(val background: Color, val key: Color)

/** The four keyboard themes as small drawings of a keyboard; the chosen one has a colored border. */
@Composable
fun ThemePicker(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    val gap = dimensionResource(R.dimen.spacing_small)
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        ThemeMode.entries.chunked(OPTIONS_PER_ROW).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                pair.forEach { mode ->
                    ThemeOption(
                        mode = mode,
                        selected = mode == selected,
                        onClick = { onSelect(mode) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeOption(mode: ThemeMode, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(dimensionResource(R.dimen.onb_card_radius))
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        label = "themeBorder",
    )
    Column(
        modifier = modifier
            .clip(shape)
            .border(dimensionResource(R.dimen.onb_card_border), borderColor, shape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(dimensionResource(R.dimen.spacing_small)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
    ) {
        ThemeSwatch(
            mode = mode,
            modifier = Modifier
                .fillMaxWidth()
                .height(dimensionResource(R.dimen.onb_swatch_height)),
        )
        Text(
            text = stringResource(labelFor(mode)),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ThemeSwatch(mode: ThemeMode, modifier: Modifier) {
    val light = SwatchPalette(colorResource(R.color.swatch_light_bg), colorResource(R.color.swatch_light_key))
    val dark = SwatchPalette(colorResource(R.color.swatch_dark_bg), colorResource(R.color.swatch_dark_key))
    val amoled = SwatchPalette(colorResource(R.color.swatch_amoled_bg), colorResource(R.color.swatch_amoled_key))
    Canvas(modifier = modifier.clip(RoundedCornerShape(dimensionResource(R.dimen.onb_swatch_radius)))) {
        when (mode) {
            ThemeMode.SYSTEM -> {
                clipRect(right = size.width * HALF) { drawKeyboard(light) }
                clipRect(left = size.width * HALF) { drawKeyboard(dark) }
            }
            ThemeMode.LIGHT -> drawKeyboard(light)
            ThemeMode.DARK -> drawKeyboard(dark)
            ThemeMode.AMOLED -> drawKeyboard(amoled)
        }
    }
}

private fun DrawScope.drawKeyboard(palette: SwatchPalette) {
    drawRect(palette.background)
    val cellWidth = size.width / SWATCH_COLUMNS
    val cellHeight = size.height / SWATCH_ROWS
    val keyWidth = cellWidth * KEY_FILL
    val keyHeight = cellHeight * KEY_FILL
    val corner = CornerRadius(keyHeight * HALF)
    repeat(SWATCH_ROWS) { row ->
        repeat(SWATCH_COLUMNS) { column ->
            drawRoundRect(
                color = palette.key,
                topLeft = Offset(
                    x = column * cellWidth + (cellWidth - keyWidth) * HALF,
                    y = row * cellHeight + (cellHeight - keyHeight) * HALF,
                ),
                size = Size(keyWidth, keyHeight),
                cornerRadius = corner,
            )
        }
    }
}

private fun labelFor(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.keyboard_theme_system
    ThemeMode.LIGHT -> R.string.keyboard_theme_light
    ThemeMode.DARK -> R.string.keyboard_theme_dark
    ThemeMode.AMOLED -> R.string.keyboard_theme_amoled
}
