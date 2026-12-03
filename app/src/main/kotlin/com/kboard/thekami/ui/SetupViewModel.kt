package com.kboard.thekami.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kboard.thekami.data.settings.KeyboardSettings
import com.kboard.thekami.data.settings.SettingsRepository
import com.kboard.thekami.data.settings.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The choices made in the welcome flow: language, keyboard theme and whether the flow is finished. */
@HiltViewModel
class SetupViewModel @Inject constructor(
    private val repository: SettingsRepository,
) : ViewModel() {
    /** Null until the saved settings have been read, so the welcome flow never flashes for returning users. */
    val onboardingDone: StateFlow<Boolean?> = repository.settings
        .map<KeyboardSettings, Boolean?> { it.onboardingDone }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null,
        )

    fun setLanguageId(id: String) {
        viewModelScope.launch { repository.setLanguageId(id) }
    }

    fun setOnboardingDone(done: Boolean) {
        viewModelScope.launch { repository.setOnboardingDone(done) }
    }

    fun setKeyboardTheme(theme: ThemeMode) {
        viewModelScope.launch { repository.appearance.setTheme(theme) }
    }

    private companion object {
        /** Keeps the flow alive across short pauses such as screen rotation. */
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
