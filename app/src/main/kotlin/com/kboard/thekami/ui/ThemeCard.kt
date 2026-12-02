package com.kboard.thekami.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.kboard.thekami.R
import com.kboard.thekami.data.settings.ThemeMode

/** Lets the user change the keyboard's colors after the welcome flow. */
@Composable
fun ThemeCard(theme: ThemeMode, onThemeChange: (ThemeMode) -> Unit) {
    SectionCard(title = stringResource(R.string.keyboard_theme_title)) {
        ThemePicker(selected = theme, onSelect = onThemeChange)
    }
}
