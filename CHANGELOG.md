# Changelog

All notable changes are recorded here. Format based on
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Kboard has not
had a public release yet.

## [Unreleased]

### Added

- Gradle build with Kotlin DSL, version catalog and wrapper (generated in CI).
- `:app` module with Hilt, and an empty `:engine` module.
- CI: debug APK, unit tests, Lint and Detekt on every push.
- Release pipeline: a signed APK and AAB published when `version.txt` changes.
- Documentation: README, ARCHITECTURE, CONTRIBUTING, CODE_OF_CONDUCT, SECURITY and decision records.
- Keyboard service with an English (US) QWERTY layout: letters, shift,
  space, backspace, enter, comma and period. Not yet tested on a device.
- Key previews, backspace hold-to-repeat and per-key haptics (adds the
  `VIBRATE` permission). CI debug builds on pushes are signed with the
  project key so installed builds can be updated in place.
- Companion app (Jetpack Compose, Material 3, dynamic color): setup guide,
  haptics setting and a typing test field. Settings are stored with
  DataStore in the new `:data` module and read by the keyboard.
- Number and symbol pages (with the Taka sign), page switching, number and
  phone fields opening on the symbols page, and sentence auto-capitalization
  for fields that ask for it.
- Language switching with a globe key (language shown on the space bar and
  remembered). Bangla (Bangladesh) phonetic typing in the Avro style, with
  conjuncts, vowel signs, anusvara and the dari (।) as the full stop.
- Suggestion strip with an animated crossfade, on-device learning (word
  frequency, recency and word pairs, stored with Room), Bangla spelling
  alternatives and mixed Bangla-English typing, incognito mode, and a button
  to delete everything learned. No learning or suggestions in password, email
  and web address fields.
- Layout settings: an optional number row, keyboard height from 80 to 140
  percent (with a drawing of the result in the app), and a switch for the key
  preview bubble. Symbol pages keep the keyboard height by using taller keys.
- Key sounds: the phone's own key clicks (different for letters, space, delete
  and enter) with a volume setting, off by default and separate from vibration.
- CI now fails if the APK asks for the internet permission.
- Documentation split by topic under `docs/`.
- Number pad: opens in number fields and from the toolbar.
- Toolbar at the left of the suggestion strip (number pad and a shortcut to the
  settings). More buttons come with later features.
- Choice of what holding the space bar does: switch language, choose another
  keyboard, or nothing.
- Documentation: `docs/status.md` lists what works and what is planned.
- Compose previews for the settings cards, so layout changes can be inspected
  without running the app.

### Changed

- The companion app uses a top app bar, softer cards and clearer row heights;
  the layout preview now shows labelled keys and a number row when enabled.
- Keyboard colours follow a Material 3 palette in both light and dark themes,
  with a divider between the suggestion strip and the keys.
- Held backspace waits briefly before refreshing suggestions, so the strip no
  longer flickers on every repeat.

### Fixed

- Settings survive a temporary DataStore read failure instead of freezing the
  keyboard on defaults.
- Rejected autocorrections are no longer forgotten when settings are refreshed;
  clearing them in the app still works.
- Numbers, phone numbers and dates no longer show word suggestions.
- Composing text is finished when switching fields or closing the keyboard.
- Sliding off a key cancels its press, and a second finger no longer steals a
  suggestion or toolbar tap. Tapping an open toolbar panel now dismisses it.
- Words typed out beat seed word pairs in the suggestion ranking, and Bangla
  suggestions keep the spelling as typed.
- Uppercase multi-letter phonetic rules (`KH`, `TH`, `SH`) map to the right
  letters, all-capital contractions are left alone, and punctuation-only tokens
  are not learned.
