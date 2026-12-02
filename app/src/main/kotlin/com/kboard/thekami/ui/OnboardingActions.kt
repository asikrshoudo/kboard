package com.kboard.thekami.ui

import com.kboard.thekami.data.settings.ThemeMode

/** What the user can change during the first-run welcome flow. */
class OnboardingActions(
    val onLanguageChange: (String) -> Unit,
    val onThemeChange: (ThemeMode) -> Unit,
    val onHeightChange: (Int) -> Unit,
    val onNumberRowChange: (Boolean) -> Unit,
    val onFinish: () -> Unit,
)
