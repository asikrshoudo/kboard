package com.kboard.thekami.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.tooling.preview.Preview
import com.kboard.thekami.R
import com.kboard.thekami.data.settings.KeyboardAppearance
import com.kboard.thekami.data.settings.KeyboardSettings
import com.kboard.thekami.data.settings.KeyboardSound
import com.kboard.thekami.data.settings.SpaceLongPress
import com.kboard.thekami.engine.layout.Layouts
import com.kboard.thekami.ui.theme.KboardTheme

/** Design-time view of the settings cards, so layout problems show up without a device. */
@Preview(showBackground = true, name = "Cards")
@Composable
fun CardsPreview() {
    KboardTheme {
        Surface(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(dimensionResource(R.dimen.spacing_medium)),
                verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
            ) {
                TypingCard(
                    hapticsEnabled = KeyboardSettings().hapticsEnabled,
                    autocorrectEnabled = KeyboardSettings().autocorrectEnabled,
                    onHapticsChange = {},
                    onAutocorrectChange = {},
                )
                SoundCard(
                    sound = KeyboardSound(enabled = true),
                    actions = SoundActions(onEnabledChange = {}, onVolumeChange = {}),
                )
                LayoutCard(
                    appearance = KeyboardAppearance(),
                    actions = LayoutActions(
                        onNumberRowChange = {},
                        onKeyPreviewChange = {},
                        onHeightChange = {},
                    ),
                )
                GesturesCard(
                    spaceLongPress = SpaceLongPress.SWITCH_LANGUAGE,
                    actions = GestureActions(onSpaceLongPressChange = {}),
                )
                KeyboardPreview(
                    rows = Layouts.rowCount(numberRow = false),
                    heightPercent = KeyboardAppearance.DEFAULT_HEIGHT_PERCENT,
                )
            }
        }
    }
}
