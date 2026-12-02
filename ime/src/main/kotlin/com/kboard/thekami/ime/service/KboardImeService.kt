package com.kboard.thekami.ime.service

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import com.kboard.thekami.data.learning.createWordStore
import com.kboard.thekami.data.settings.KeyboardAppearance
import com.kboard.thekami.data.settings.KeyboardBehavior
import com.kboard.thekami.data.settings.KeyboardSettings
import com.kboard.thekami.data.settings.KeyboardSound
import com.kboard.thekami.data.settings.SpaceLongPress
import com.kboard.thekami.data.settings.createSettingsRepository
import com.kboard.thekami.engine.input.KeyInputHandler
import com.kboard.thekami.engine.language.Language
import com.kboard.thekami.engine.layout.ControlAction
import com.kboard.thekami.engine.layout.Key
import com.kboard.thekami.engine.layout.Layer
import com.kboard.thekami.engine.layout.Layouts
import com.kboard.thekami.engine.suggest.LearningPolicy
import com.kboard.thekami.engine.suggest.Seeds
import com.kboard.thekami.engine.suggest.Suggestion
import com.kboard.thekami.engine.suggest.SuggestionProvider
import com.kboard.thekami.engine.suggest.SuggestionRequest
import com.kboard.thekami.ime.feedback.KeyHaptics
import com.kboard.thekami.ime.feedback.KeySounds
import com.kboard.thekami.ime.input.EditorTraits
import com.kboard.thekami.ime.input.InputConnectionEditor
import com.kboard.thekami.ime.render.KeyListener
import com.kboard.thekami.ime.render.KeyboardView
import com.kboard.thekami.ime.render.ToolbarAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * The system-facing keyboard service. Wires the view to input, feedback,
 * settings, suggestions, autocorrect and learning, and applies the privacy
 * rules for each text field.
 */
class KboardImeService : InputMethodService() {
    // Main dispatcher: the input handler is only ever touched on the main thread.
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val editor = InputConnectionEditor(
        connection = { currentInputConnection },
        editorInfo = { currentInputEditorInfo },
    )
    private val wordStore by lazy { createWordStore(applicationContext) }
    private val settingsRepository by lazy { createSettingsRepository(applicationContext) }
    private val provider by lazy { SuggestionProvider(wordStore, Seeds::of, System::currentTimeMillis) }
    private val haptics by lazy { KeyHaptics(this) }
    private val sounds by lazy { KeySounds(this) }
    private val inputHandler = KeyInputHandler(
        editor,
        corrections = { word -> serviceScope.launch { settingsRepository.addIgnoredCorrection(word) } },
    ) { previous, word ->
        serviceScope.launch { wordStore.record(previous, word, System.currentTimeMillis()) }
    }

    private var keyboardView: KeyboardView? = null
    private var suggestions: List<Suggestion> = emptyList()
    private var suggestionJob: Job? = null

    private var hapticsEnabled = KeyboardSettings().hapticsEnabled
    private var incognito = KeyboardSettings().incognitoEnabled
    private var autocorrectEnabled = KeyboardSettings().autocorrectEnabled
    private var appearance = KeyboardAppearance()
    private var sound = KeyboardSound()
    private var behavior = KeyboardBehavior()

    // Facts about the focused text field, set in onStartInputView.
    private var sensitiveField = false
    private var noLearning = false
    private var noSuggestions = false

    private val keyListener = object : KeyListener {
        override fun onKeyPress(key: Key) {
            if (hapticsEnabled) haptics.perform(key)
            if (sound.enabled) sounds.perform(key, sound.gain)
            typeKey(key)
        }

        override fun onKeyRepeat(key: Key) = typeKey(key)

        override fun onKeyLongPress(key: Key) {
            if (hapticsEnabled) haptics.perform(key)
            if (sound.enabled) sounds.perform(key, sound.gain)
            when (behavior.spaceLongPress) {
                SpaceLongPress.SWITCH_LANGUAGE ->
                    typeKey(Key.Control(ControlAction.SWITCH_LANGUAGE, KEY_WEIGHT))

                SpaceLongPress.KEYBOARD_PICKER ->
                    getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
                SpaceLongPress.NOTHING -> Unit
            }
        }

        override fun onSuggestionPick(index: Int) {
            val suggestion = suggestions.getOrNull(index) ?: return
            if (hapticsEnabled) haptics.suggestionSelected()
            if (sound.enabled) sounds.suggestionSelected(sound.gain)
            inputHandler.acceptSuggestion(suggestion)
            showCurrentState()
        }

        override fun onToolbarAction(action: ToolbarAction) {
            if (hapticsEnabled) haptics.suggestionSelected()
            if (sound.enabled) sounds.suggestionSelected(sound.gain)
            when (action) {
                ToolbarAction.NUMPAD -> {
                    inputHandler.showLayer(Layer.NUMPAD)
                    showCurrentState()
                }
                ToolbarAction.SETTINGS -> openCompanionApp()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        serviceScope.launch {
            settingsRepository.settings.collect { settings ->
                val language = Language.fromId(settings.languageId)
                if (language != inputHandler.language) inputHandler.setLanguage(language)
                hapticsEnabled = settings.hapticsEnabled
                incognito = settings.incognitoEnabled
                autocorrectEnabled = settings.autocorrectEnabled
                appearance = settings.appearance
                sound = settings.sound
                behavior = settings.behavior
                inputHandler.applyIgnoredCorrections(settings.ignoredCorrections)
                applyFieldRules()
                // A changed number row, height, preview or gesture choice shows up at once.
                showCurrentState()
            }
        }
    }

    override fun onDestroy() {
        editor.finishPreviousComposing()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val layout = Layouts.layoutFor(inputHandler.language, inputHandler.layer, appearance.numberRowEnabled)
        return KeyboardView(this, layout, keyListener).also {
            keyboardView = it
            showCurrentState()
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        // A Bangla word mid-composition must not stay underlined in the old field.
        editor.finishPreviousComposing()
        val inputType = info?.inputType ?: 0
        sensitiveField = EditorTraits.isSensitive(inputType)
        noLearning = EditorTraits.noPersonalizedLearning(info?.imeOptions ?: 0)
        noSuggestions = EditorTraits.wantsNoSuggestions(inputType)
        inputHandler.start(
            startLayer = EditorTraits.startLayer(inputType),
            autoCapitalize = EditorTraits.wantsSentenceCapitals(inputType),
        )
        applyFieldRules()
        showCurrentState()
    }

    /**
     * The transparent area above the suggestion strip floats over the app
     * instead of pushing it up, and touches there reach the app underneath.
     */
    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        val overlay = keyboardView?.overlayHeight ?: return
        outInsets.contentTopInsets += overlay
        outInsets.visibleTopInsets += overlay
    }

    private fun typeKey(key: Key) {
        val languageBefore = inputHandler.language
        inputHandler.onKey(key)
        if (inputHandler.language != languageBefore) {
            val id = inputHandler.language.id
            serviceScope.launch { settingsRepository.setLanguageId(id) }
        }
        showCurrentState()
    }

    /** Learning, suggestions and autocorrect each depend on the field and on the user's settings. */
    private fun applyFieldRules() {
        inputHandler.learningAllowed = LearningPolicy.isLearningAllowed(sensitiveField, noLearning, incognito)
        inputHandler.autocorrectAllowed = autocorrectEnabled && suggestionsAllowed()
    }

    private fun suggestionsAllowed(): Boolean = LearningPolicy.isSuggestingAllowed(sensitiveField) && !noSuggestions

    private fun showCurrentState() {
        val view = keyboardView ?: return
        val numberRow = appearance.numberRowEnabled
        view.setLayout(
            Layouts.layoutFor(inputHandler.language, inputHandler.layer, numberRow),
            Layouts.rowCount(numberRow),
        )
        view.heightPercent = appearance.heightPercent
        view.keyPreviewEnabled = appearance.keyPreviewEnabled
        view.theme = appearance.theme
        view.spaceLongPressEnabled = behavior.spaceLongPress != SpaceLongPress.NOTHING
        view.shiftActive = inputHandler.shifted
        view.spaceLabel = inputHandler.language.nativeName
        refreshSuggestions(view)
    }

    private fun refreshSuggestions(view: KeyboardView) {
        suggestionJob?.cancel()
        if (!suggestionsAllowed()) {
            suggestions = emptyList()
            view.setSuggestions(emptyList())
            return
        }
        suggestionJob = serviceScope.launch {
            // Held backspace repeats many times a second; wait for the last key
            // before querying learned words and restarting the fade animation.
            delay(SUGGESTION_DELAY_MS)
            if (!isActive) return@launch
            val request = SuggestionRequest(
                language = inputHandler.language,
                composingLatin = inputHandler.composingLatin,
                textBeforeCursor = editor.textBeforeCursor(CONTEXT_CHARS).orEmpty(),
            )
            val found = provider.suggest(request)
            // The view may have been rebuilt while the database query ran.
            if (keyboardView === view) {
                suggestions = found
                view.setSuggestions(found.map { it.text })
            }
        }
    }

    private companion object {
        /** Enough text before the cursor to find the current and the previous word. */
        const val CONTEXT_CHARS = 64

        /** Width weight of a control key created from a long press on space. */
        const val KEY_WEIGHT = 1f

        /** Quiet period before suggestions are recomputed. */
        const val SUGGESTION_DELAY_MS = 80L
    }
}
