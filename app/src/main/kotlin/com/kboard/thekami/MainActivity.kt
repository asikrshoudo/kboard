package com.kboard.thekami

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.kboard.thekami.setup.KeyboardStatus
import com.kboard.thekami.ui.GestureActions
import com.kboard.thekami.ui.HomeActions
import com.kboard.thekami.ui.HomeScreen
import com.kboard.thekami.ui.LayoutActions
import com.kboard.thekami.ui.OnboardingActions
import com.kboard.thekami.ui.OnboardingScreen
import com.kboard.thekami.ui.SettingsViewModel
import com.kboard.thekami.ui.SetupViewModel
import com.kboard.thekami.ui.SoundActions
import com.kboard.thekami.ui.theme.KboardTheme
import dagger.hilt.android.AndroidEntryPoint

/** Companion app: first-run welcome flow, then the setup guide and settings for the keyboard. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: SettingsViewModel by viewModels()
    private val setupViewModel: SetupViewModel by viewModels()
    private var resumeCount by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val status = KeyboardStatus(this)
        val actions = HomeActions(
            onHapticsChange = viewModel::setHapticsEnabled,
            onAutocorrectChange = viewModel::setAutocorrectEnabled,
            onIncognitoChange = viewModel::setIncognitoEnabled,
            onResetLearning = viewModel::resetLearnedData,
            onThemeChange = setupViewModel::setKeyboardTheme,
            layout = LayoutActions(
                onNumberRowChange = viewModel::setNumberRowEnabled,
                onKeyPreviewChange = viewModel::setKeyPreviewEnabled,
                onHeightChange = viewModel::setKeyboardHeightPercent,
            ),
            sound = SoundActions(
                onEnabledChange = viewModel::setSoundEnabled,
                onVolumeChange = viewModel::setSoundVolumePercent,
            ),
            gestures = GestureActions(onSpaceLongPressChange = viewModel::setSpaceLongPress),
        )
        val onboardingActions = OnboardingActions(
            onLanguageChange = setupViewModel::setLanguageId,
            onThemeChange = setupViewModel::setKeyboardTheme,
            onHeightChange = viewModel::setKeyboardHeightPercent,
            onNumberRowChange = viewModel::setNumberRowEnabled,
            onFinish = { setupViewModel.setOnboardingDone(true) },
        )
        setContent {
            KboardTheme {
                val settings by viewModel.settings.collectAsState()
                val onboardingDone by setupViewModel.onboardingDone.collectAsState()
                when (onboardingDone) {
                    // Saved settings are still loading: show a blank screen, not the welcome flow.
                    null -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                    false -> OnboardingScreen(status, resumeCount, settings, onboardingActions)
                    true -> HomeScreen(status, resumeCount, settings, actions)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeCount++
    }
}
