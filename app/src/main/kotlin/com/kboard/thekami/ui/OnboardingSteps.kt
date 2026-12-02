package com.kboard.thekami.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.kboard.thekami.R
import com.kboard.thekami.data.settings.KeyboardAppearance
import com.kboard.thekami.data.settings.ThemeMode
import com.kboard.thekami.engine.language.Language
import com.kboard.thekami.engine.layout.Layouts
import kotlin.math.roundToInt

/** Slider stops between the smallest and the largest height, not counting the two ends. */
private const val SIZE_STEPS =
    (KeyboardAppearance.MAX_HEIGHT_PERCENT - KeyboardAppearance.MIN_HEIGHT_PERCENT) /
        KeyboardAppearance.HEIGHT_STEP_PERCENT - 1

@Composable
internal fun WelcomeStep(animate: Boolean, onFinished: () -> Unit) {
    val lines = listOf(
        stringResource(R.string.onb_hello),
        stringResource(R.string.onb_intro),
        stringResource(R.string.onb_story),
        stringResource(R.string.onb_privacy),
    )
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Typewriter(lines = lines, animate = animate, onFinished = onFinished)
    }
}

@Composable
internal fun LanguageStep(selected: Language, onSelect: (Language) -> Unit) {
    StepLayout(
        title = stringResource(R.string.onb_language_title),
        subtitle = stringResource(R.string.onb_language_subtitle),
    ) {
        Language.entries.forEach { language ->
            ChoiceCard(
                title = language.nativeName,
                description = stringResource(hintFor(language)),
                selected = language == selected,
                onClick = { onSelect(language) },
            )
        }
    }
}

@Composable
internal fun ThemeStep(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    StepLayout(
        title = stringResource(R.string.onb_theme_title),
        subtitle = stringResource(R.string.onb_theme_subtitle),
    ) {
        ThemePicker(selected = selected, onSelect = onSelect)
    }
}

@Composable
internal fun SizeStep(
    appearance: KeyboardAppearance,
    onHeightChange: (Int) -> Unit,
    onNumberRowChange: (Boolean) -> Unit,
) {
    // The slider moves freely while the finger drags; the choice is saved when it lifts.
    var sliderValue by remember(appearance.heightPercent) {
        mutableFloatStateOf(appearance.heightPercent.toFloat())
    }
    val percent = sliderValue.roundToInt()
    StepLayout(
        title = stringResource(R.string.onb_size_title),
        subtitle = stringResource(R.string.onb_size_subtitle),
    ) {
        KeyboardPreview(rows = Layouts.rowCount(appearance.numberRowEnabled), heightPercent = percent)
        Text(text = stringResource(R.string.height_title, percent))
        Slider(
            value = sliderValue,
            onValueChange = { sliderValue = it },
            onValueChangeFinished = { onHeightChange(sliderValue.roundToInt()) },
            valueRange = KeyboardAppearance.MIN_HEIGHT_PERCENT.toFloat()..
                KeyboardAppearance.MAX_HEIGHT_PERCENT.toFloat(),
            steps = SIZE_STEPS,
        )
        SwitchRow(
            title = stringResource(R.string.number_row_title),
            description = stringResource(R.string.number_row_description),
            checked = appearance.numberRowEnabled,
            onCheckedChange = onNumberRowChange,
        )
    }
}

@Composable
internal fun EnableStep(enabled: Boolean, selected: Boolean, onEnable: () -> Unit, onSelect: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val ready = enabled && selected
    LaunchedEffect(ready) {
        if (ready) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    StepLayout(
        title = stringResource(R.string.onb_enable_title),
        subtitle = stringResource(R.string.onb_enable_subtitle),
    ) {
        SetupRow(
            title = stringResource(R.string.step_enable_title),
            description = stringResource(R.string.step_enable_description),
            action = stringResource(R.string.step_enable_action),
            done = enabled,
            actionEnabled = true,
            onClick = onEnable,
        )
        SetupRow(
            title = stringResource(R.string.step_select_title),
            description = stringResource(R.string.step_select_description),
            action = stringResource(R.string.step_select_action),
            done = selected,
            actionEnabled = enabled,
            onClick = onSelect,
        )
    }
}

@Composable
internal fun DoneStep() {
    StepLayout(
        title = stringResource(R.string.onb_done_title),
        subtitle = stringResource(R.string.onb_done_subtitle),
    ) {
        TryItCard()
    }
}

@Composable
private fun StepLayout(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
    ) {
        Text(text = title, style = MaterialTheme.typography.headlineMedium)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

@Composable
private fun ChoiceCard(title: String, description: String, selected: Boolean, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(dimensionResource(R.dimen.onb_card_radius))
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        label = "choiceBorder",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(dimensionResource(R.dimen.onb_card_border), borderColor, shape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .padding(dimensionResource(R.dimen.spacing_medium)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        RadioButton(selected = selected, onClick = null)
    }
}

@Composable
private fun SetupRow(
    title: String,
    description: String,
    action: String,
    done: Boolean,
    actionEnabled: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(dimensionResource(R.dimen.onb_card_radius))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, shape)
            .padding(dimensionResource(R.dimen.spacing_medium)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
    ) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        Text(text = description, style = MaterialTheme.typography.bodyMedium)
        if (done) {
            Text(
                text = stringResource(R.string.step_check) + " " + stringResource(R.string.step_done),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        } else {
            FilledTonalButton(onClick = onClick, enabled = actionEnabled) { Text(action) }
        }
    }
}

private fun hintFor(language: Language): Int = when (language) {
    Language.ENGLISH_US -> R.string.onb_language_english_hint
    Language.BANGLA_PHONETIC -> R.string.onb_language_bangla_hint
}
