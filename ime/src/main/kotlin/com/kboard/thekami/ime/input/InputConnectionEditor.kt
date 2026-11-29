package com.kboard.thekami.ime.input

import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import com.kboard.thekami.engine.input.TextEditor

/**
 * [TextEditor] backed by the current Android [InputConnection]. Both are read
 * through lambdas because the system replaces them whenever the focused field
 * changes.
 */
internal class InputConnectionEditor(
    private val connection: () -> InputConnection?,
    private val editorInfo: () -> EditorInfo?,
) : TextEditor {
    // Remembered so a composing region can be closed in the field we just left.
    private var lastConnection: InputConnection? = null

    private fun current(): InputConnection? = connection()?.also { lastConnection = it }

    /** Closes any composing region in the previous field, before its connection is replaced. */
    fun finishPreviousComposing() {
        lastConnection?.finishComposingText()
        lastConnection = null
    }

    override fun commitText(text: String) {
        current()?.commitText(text, CURSOR_AFTER_TEXT)
    }

    override fun setComposingText(text: String) {
        current()?.setComposingText(text, CURSOR_AFTER_TEXT)
    }

    override fun finishComposing() {
        current()?.finishComposingText()
    }

    override fun replaceBeforeCursor(deleteLength: Int, text: String) {
        val input = current() ?: return
        input.beginBatchEdit()
        input.deleteSurroundingText(deleteLength, 0)
        input.commitText(text, CURSOR_AFTER_TEXT)
        input.endBatchEdit()
    }

    override fun deleteBackward() {
        val input = current() ?: return
        if (input.getSelectedText(NO_FLAGS).isNullOrEmpty()) {
            // Code points, so emoji and other surrogate pairs are removed whole.
            input.deleteSurroundingTextInCodePoints(1, 0)
        } else {
            input.commitText("", CURSOR_AFTER_TEXT)
        }
    }

    override fun textBeforeCursor(length: Int): String? =
        current()?.getTextBeforeCursor(length, NO_FLAGS)?.toString()

    override fun performEnter() {
        val input = current() ?: return
        val options = editorInfo()?.imeOptions ?: 0
        val action = options and EditorInfo.IME_MASK_ACTION
        val hasAction = action != EditorInfo.IME_ACTION_NONE &&
            action != EditorInfo.IME_ACTION_UNSPECIFIED &&
            (options and EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0
        if (hasAction) {
            input.performEditorAction(action)
        } else {
            input.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            input.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
    }

    private companion object {
        /** commitText argument: put the cursor right after the inserted text. */
        const val CURSOR_AFTER_TEXT = 1

        /** getTextBeforeCursor and getSelectedText argument: no special flags. */
        const val NO_FLAGS = 0
    }
}
