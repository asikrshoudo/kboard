package com.kboard.thekami.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import com.kboard.thekami.R
import com.kboard.thekami.data.settings.KeyboardSettings
import com.kboard.thekami.engine.language.Language
import com.kboard.thekami.setup.KeyboardStatus
import kotlinx.coroutines.delay

private enum class Step { WELCOME, LANGUAGE, THEME, SIZE, ENABLE, DONE }

private const val STEP_MS = 450
private const val SLIDE_DIVISOR = 6
private const val POLL_MS = 600L

/** What the system says about Kboard right now. */
private class KeyboardState(
    val status: KeyboardStatus,
    val enabled: Boolean = false,
    val selected: Boolean = false,
) {
    val ready: Boolean get() = enabled && selected
}

/** Whether the typed greeting has finished, and how to say so. */
private class WelcomeState(val done: Boolean, val onDone: () -> Unit)

/**
 * The first-run flow: typed greeting, then language, theme, size and turning
 * the keyboard on. [refreshKey] changes whenever the app returns to the
 * foreground, and the enable step also re-checks while it is on screen.
 */
@Composable
fun OnboardingScreen(
    status: KeyboardStatus,
    refreshKey: Int,
    settings: KeyboardSettings,
    actions: OnboardingActions,
) {
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    var welcomeDone by rememberSaveable { mutableStateOf(false) }
    val step = Step.entries[stepIndex]
    val keyboard = rememberKeyboardState(status, refreshKey, polling = step == Step.ENABLE)
    val welcome = WelcomeState(welcomeDone) { welcomeDone = true }
    BackHandler(enabled = stepIndex > 0) { stepIndex-- }

    val buttonVisible = step != Step.WELCOME || welcomeDone
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        OnboardingBackground(blurred = buttonVisible)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(dimensionResource(R.dimen.onb_padding)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
        ) {
            if (step != Step.WELCOME) {
                StepProgress(current = stepIndex - 1, total = Step.entries.size - 1)
            }
            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = { stepTransition() },
                label = "onboardingStep",
            ) { target ->
                StepContent(target, keyboard, settings, actions, welcome)
            }
            OnboardingFooter(
                step = step,
                visible = buttonVisible,
                canAdvance = canAdvance(step, welcomeDone, keyboard.ready),
                onNext = { if (step == Step.DONE) actions.onFinish() else stepIndex++ },
                onSkip = { stepIndex++ },
            )
        }
    }
}

/** Reads the system state, and keeps re-reading it every moment while [polling] is true. */
@Composable
private fun rememberKeyboardState(status: KeyboardStatus, refreshKey: Int, polling: Boolean): KeyboardState {
    var state by remember { mutableStateOf(KeyboardState(status)) }
    LaunchedEffect(polling, refreshKey) {
        while (polling) {
            state = KeyboardState(status, status.isEnabled(), status.isSelected())
            delay(POLL_MS)
        }
    }
    return state
}

@Composable
private fun StepContent(
    step: Step,
    keyboard: KeyboardState,
    settings: KeyboardSettings,
    actions: OnboardingActions,
    welcome: WelcomeState,
) {
    when (step) {
        Step.WELCOME -> WelcomeStep(animate = !welcome.done, onFinished = welcome.onDone)
        Step.LANGUAGE -> LanguageStep(
            selected = Language.fromId(settings.languageId),
            onSelect = { actions.onLanguageChange(it.id) },
        )
        Step.THEME -> ThemeStep(settings.appearance.theme, actions.onThemeChange)
        Step.SIZE -> SizeStep(settings.appearance, actions.onHeightChange, actions.onNumberRowChange)
        Step.ENABLE -> EnableStep(
            enabled = keyboard.enabled,
            selected = keyboard.selected,
            onEnable = keyboard.status::openInputSettings,
            onSelect = keyboard.status::showPicker,
        )
        Step.DONE -> DoneStep()
    }
}

@Composable
private fun OnboardingFooter(
    step: Step,
    visible: Boolean,
    canAdvance: Boolean,
    onNext: () -> Unit,
    onSkip: () -> Unit,
) {
    val isLast = step == Step.DONE
    val showSkip = step == Step.ENABLE && !canAdvance
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showSkip) {
            TextButton(onClick = onSkip) { Text(stringResource(R.string.onb_skip)) }
        } else {
            Spacer(modifier = Modifier)
        }
        NextButton(
            visible = visible,
            enabled = canAdvance,
            finish = isLast,
            label = stringResource(if (isLast) R.string.onb_finish else R.string.onb_next),
            onClick = onNext,
        )
    }
}

private fun canAdvance(step: Step, welcomeDone: Boolean, keyboardReady: Boolean): Boolean = when (step) {
    Step.WELCOME -> welcomeDone
    Step.ENABLE -> keyboardReady
    else -> true
}

private fun AnimatedContentTransitionScope<Step>.stepTransition(): ContentTransform =
    (fadeIn(tween(STEP_MS)) + slideInHorizontally(tween(STEP_MS)) { it / SLIDE_DIVISOR }) togetherWith
        (fadeOut(tween(STEP_MS / 2)) + slideOutHorizontally(tween(STEP_MS)) { -it / SLIDE_DIVISOR })
