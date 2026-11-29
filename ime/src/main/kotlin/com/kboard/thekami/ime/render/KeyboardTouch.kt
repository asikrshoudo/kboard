package com.kboard.thekami.ime.render

import android.util.SparseArray
import android.view.MotionEvent
import android.view.View
import com.kboard.thekami.engine.layout.ControlAction
import com.kboard.thekami.engine.layout.Key
import com.kboard.thekami.engine.layout.LayoutGeometry
import com.kboard.thekami.engine.layout.PlacedKey

/**
 * Turns touches on the keyboard into key, suggestion and toolbar events. Keys
 * fire on touch-down for the lowest latency, and every finger is tracked so
 * fast two-thumb typing works. The one exception is the space bar while holding
 * it does something: it is typed when the finger lifts, because only then is it
 * known that this was not a long press.
 *
 * A finger that slides off what it pressed cancels that press. The transparent
 * area above the strip reports an unconsumed touch so the app below can use it.
 */
internal class KeyboardTouch(
    private val view: View,
    private val style: KeyboardStyle,
    private val listener: KeyListener,
    private val strip: SuggestionStrip,
    private val toolbar: ToolbarStrip,
) {
    /** The keys on screen, in key coordinates. Set by the view. */
    var placedKeys: List<PlacedKey> = emptyList()

    /** The keys that are held down, for drawing them pressed. */
    val held = SparseArray<PlacedKey>()

    /** True when holding the space bar does something. */
    var spaceLongPressEnabled = false

    private val repeater = KeyRepeater(view, listener)
    private val longPress = KeyLongPress(view) { listener.onKeyLongPress(it) }
    private var deferredSpacePointer = NO_POINTER
    private var deferredSpace: Key? = null

    /** Returns true when the keyboard used this event. */
    fun onTouch(event: MotionEvent): Boolean = when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> down(event, event.actionIndex)
        MotionEvent.ACTION_POINTER_DOWN -> {
            down(event, event.actionIndex)
            true
        }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
            up(event, event.actionIndex)
            true
        }
        MotionEvent.ACTION_MOVE -> {
            move(event)
            true
        }
        MotionEvent.ACTION_CANCEL -> {
            reset()
            false
        }
        else -> false
    }

    /** Forgets every finger and timer, for when the keys change or the view goes away. */
    fun reset() {
        held.clear()
        repeater.stop()
        longPress.cancel()
        deferredSpacePointer = NO_POINTER
        deferredSpace = null
        strip.cancelTouch()
        toolbar.cancelTouch()
    }

    private fun down(event: MotionEvent, index: Int): Boolean {
        val x = event.getX(index)
        val y = event.getY(index)
        val pointerId = event.getPointerId(index)
        var consumed = false
        if (toolbar.inBand(y)) {
            // An open toolbar covers the whole strip; there is nothing else to tap.
            consumed = toolbar.touchDown(pointerId, x, y) ||
                (toolbar.isOpen || strip.touchDown(pointerId, x - toolbar.buttonWidth, y, stripWidth))
        } else {
            val placed = LayoutGeometry.keyAt(placedKeys, x - style.edgePadding, y - style.previewHeadroom)
            if (placed != null) {
                held.put(pointerId, placed)
                view.invalidate()
                pressKey(pointerId, placed.key)
                consumed = true
            }
        }
        return consumed
    }

    private val stripWidth: Float get() = (view.width - toolbar.buttonWidth).coerceAtLeast(0f)

    private fun pressKey(pointerId: Int, key: Key) {
        val isSpace = key is Key.Control && key.action == ControlAction.SPACE
        if (spaceLongPressEnabled && isSpace) {
            deferredSpacePointer = pointerId
            deferredSpace = key
            longPress.start(pointerId, key)
        } else {
            listener.onKeyPress(key)
            repeater.start(pointerId, key)
        }
    }

    private fun up(event: MotionEvent, index: Int) {
        val pointerId = event.getPointerId(index)
        val x = event.getX(index)
        val y = event.getY(index)
        toolbar.touchUp(pointerId, x, y)?.let(listener::onToolbarAction)
        strip.touchUp(pointerId, x - toolbar.buttonWidth, y, stripWidth)?.let(listener::onSuggestionPick)
        releaseKey(pointerId)
        held.remove(pointerId)
        view.invalidate()
    }

    private fun move(event: MotionEvent) {
        for (index in 0 until event.pointerCount) {
            val pointerId = event.getPointerId(index)
            val x = event.getX(index) - style.edgePadding
            val y = event.getY(index)
            val placed = held[pointerId]
            if (placed != null && !placed.bounds.contains(x, y - style.previewHeadroom)) {
                // Sliding off a key stops repeats and long presses, and does not type.
                cancelPointer(pointerId)
            }
            if (!strip.inBand(y)) strip.cancelTouch(pointerId)
            if (!toolbar.inBand(y)) toolbar.cancelTouch(pointerId)
        }
    }

    private fun releaseKey(pointerId: Int) {
        repeater.stopIfHeldBy(pointerId)
        val wasLongPress = longPress.finish(pointerId)
        if (pointerId == deferredSpacePointer) {
            deferredSpacePointer = NO_POINTER
            if (!wasLongPress) deferredSpace?.let { listener.onKeyPress(it) }
            deferredSpace = null
        }
    }

    private fun cancelPointer(pointerId: Int) {
        repeater.stopIfHeldBy(pointerId)
        // A space that slides off must not be typed on the way out.
        if (pointerId == deferredSpacePointer) {
            longPress.cancel()
            deferredSpacePointer = NO_POINTER
            deferredSpace = null
        }
        held.remove(pointerId)
        view.invalidate()
    }

    private companion object {
        const val NO_POINTER = -1
    }
}
