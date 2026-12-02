package com.kboard.thekami.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import com.kboard.thekami.R
import com.kboard.thekami.data.settings.KeyboardSettings
import com.kboard.thekami.setup.KeyboardStatus

/**
 * The home screen, shown once the welcome flow is done. [refreshKey] changes
 * every time the app returns to the foreground, so the setup steps re-check the
 * system state. The layout card sits next to the "Try it" field so a changed
 * layout can be seen on the real keyboard right away.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    status: KeyboardStatus,
    refreshKey: Int,
    settings: KeyboardSettings,
    actions: HomeActions,
) {
    val enabled = remember(refreshKey) { status.isEnabled() }
    val selected = remember(refreshKey) { status.isSelected() }
    val spacing = dimensionResource(R.dimen.spacing_medium)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(spacing),
            verticalArrangement = Arrangement.spacedBy(spacing),
        ) {
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SetupCard(enabled, selected, status::openInputSettings, status::showPicker)
            TypingCard(
                hapticsEnabled = settings.hapticsEnabled,
                autocorrectEnabled = settings.autocorrectEnabled,
                onHapticsChange = actions.onHapticsChange,
                onAutocorrectChange = actions.onAutocorrectChange,
            )
            SoundCard(settings.sound, actions.sound)
            ThemeCard(settings.appearance.theme, actions.onThemeChange)
            LayoutCard(settings.appearance, actions.layout)
            GesturesCard(settings.behavior.spaceLongPress, actions.gestures)
            TryItCard()
            LearningCard(settings.incognitoEnabled, actions.onIncognitoChange, actions.onResetLearning)
            PrivacyCard()
        }
    }
}
