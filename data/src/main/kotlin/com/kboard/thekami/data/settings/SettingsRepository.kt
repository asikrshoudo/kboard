package com.kboard.thekami.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen

/**
 * Reads and writes [KeyboardSettings] on the device. Nothing leaves the phone.
 * The layout, sound and gesture choices are saved through [appearance], [sound]
 * and [behavior].
 */
class SettingsRepository internal constructor(private val store: DataStore<Preferences>) {
    /** Saves how the keyboard looks and is laid out. */
    val appearance = AppearanceEditor(store)

    /** Saves the key sound choices. */
    val sound = SoundEditor(store)

    /** Saves the gesture choices. */
    val behavior = BehaviorEditor(store)

    val settings: Flow<KeyboardSettings> = store.data
        .retryWhen { error, _ ->
            if (error is IOException) {
                // Use defaults for now, then try again: a temporary read problem
                // must not silence this flow for the lifetime of the keyboard.
                emit(emptyPreferences())
                delay(RETRY_DELAY_MS)
                true
            } else {
                false
            }
        }
        .map { preferences ->
            KeyboardSettings(
                hapticsEnabled = preferences[PreferenceKeys.HAPTICS_ENABLED] ?: DEFAULTS.hapticsEnabled,
                languageId = preferences[PreferenceKeys.LANGUAGE_ID] ?: DEFAULTS.languageId,
                incognitoEnabled = preferences[PreferenceKeys.INCOGNITO_ENABLED] ?: DEFAULTS.incognitoEnabled,
                autocorrectEnabled = preferences[PreferenceKeys.AUTOCORRECT_ENABLED] ?: DEFAULTS.autocorrectEnabled,
                ignoredCorrections = preferences[PreferenceKeys.IGNORED_CORRECTIONS] ?: DEFAULTS.ignoredCorrections,
                onboardingDone = preferences[PreferenceKeys.ONBOARDING_DONE] ?: DEFAULTS.onboardingDone,
                appearance = AppearanceEditor.read(preferences),
                sound = SoundEditor.read(preferences),
                behavior = BehaviorEditor.read(preferences),
            )
        }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        store.edit { it[PreferenceKeys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setLanguageId(id: String) {
        store.edit { it[PreferenceKeys.LANGUAGE_ID] = id }
    }

    suspend fun setIncognitoEnabled(enabled: Boolean) {
        store.edit { it[PreferenceKeys.INCOGNITO_ENABLED] = enabled }
    }

    suspend fun setAutocorrectEnabled(enabled: Boolean) {
        store.edit { it[PreferenceKeys.AUTOCORRECT_ENABLED] = enabled }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        store.edit { it[PreferenceKeys.ONBOARDING_DONE] = done }
    }

    /** Remembers that the user wants [word] left alone. */
    suspend fun addIgnoredCorrection(word: String) {
        store.edit {
            it[PreferenceKeys.IGNORED_CORRECTIONS] = (it[PreferenceKeys.IGNORED_CORRECTIONS] ?: emptySet()) + word
        }
    }

    suspend fun clearIgnoredCorrections() {
        store.edit { it.remove(PreferenceKeys.IGNORED_CORRECTIONS) }
    }

    private companion object {
        val DEFAULTS = KeyboardSettings()

        /** Long enough not to spin on a broken preferences file, short enough to recover quickly. */
        const val RETRY_DELAY_MS = 1_000L
    }
}
