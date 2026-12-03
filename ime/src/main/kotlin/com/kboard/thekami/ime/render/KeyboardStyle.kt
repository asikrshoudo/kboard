package com.kboard.thekami.ime.render

import android.content.Context
import android.content.res.Configuration
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import com.kboard.thekami.data.settings.ThemeMode
import com.kboard.thekami.engine.layout.ControlAction
import com.kboard.thekami.ime.R
import kotlin.math.roundToInt

/**
 * Dimensions, colors, paints, labels and icons for drawing the keyboard.
 * Sizes are resolved once; colors follow [applyTheme].
 */
internal class KeyboardStyle(private val context: Context, theme: ThemeMode = ThemeMode.SYSTEM) {
    private val resources = context.resources

    val keyHeight: Float = resources.getDimension(R.dimen.kb_key_height)

    /** Space kept free on each side of a key; two insets make the gap between keys. */
    val keyInset: Float = resources.getDimension(R.dimen.kb_key_gap) / 2f
    val edgePadding: Float = resources.getDimension(R.dimen.kb_edge_padding)
    val cornerRadius: Float = resources.getDimension(R.dimen.kb_key_corner_radius)
    val iconHalfSize: Int = (resources.getDimension(R.dimen.kb_icon_size) / 2f).roundToInt()

    /** Height of the transparent area above the keys; the suggestion strip fills its lower part. */
    val previewHeadroom: Int = resources.getDimensionPixelSize(R.dimen.kb_preview_headroom)
    val previewHeight: Float = resources.getDimension(R.dimen.kb_preview_height)
    val previewCornerRadius: Float = resources.getDimension(R.dimen.kb_preview_corner_radius)

    val stripHeight: Int = resources.getDimensionPixelSize(R.dimen.kb_strip_height)
    val stripRise: Float = resources.getDimension(R.dimen.kb_strip_rise)
    val stripAnimationMs: Long = resources.getInteger(R.integer.kb_strip_animation_ms).toLong()
    val stripStaggerMs: Long = resources.getInteger(R.integer.kb_strip_stagger_ms).toLong()

    val backgroundPaint: Paint = fill()
    val keyPaint: Paint = fill()
    val controlPaint: Paint = fill()
    val pressedPaint: Paint = fill()
    val previewPaint: Paint = fill()
    val dividerPaint: Paint = fill()

    var textColor: Int = 0
        private set
    private val textPaints = mutableListOf<Paint>()
    val textPaint: Paint = textPaint(R.dimen.kb_text_size)
    val previewTextPaint: Paint = textPaint(R.dimen.kb_preview_text_size)
    val labelPaint: Paint = textPaint(R.dimen.kb_label_text_size)
    val stripPaint: Paint = textPaint(R.dimen.kb_strip_text_size)
    val stripPrimaryPaint: Paint = textPaint(R.dimen.kb_strip_text_size).apply { typeface = Typeface.DEFAULT_BOLD }
    val textBaselineOffset: Float = baselineOffset(textPaint)
    val previewTextBaselineOffset: Float = baselineOffset(previewTextPaint)
    val labelBaselineOffset: Float = baselineOffset(labelPaint)
    val stripBaselineOffset: Float = baselineOffset(stripPaint)

    private val icons: Map<ControlAction, Drawable> = mapOf(
        ControlAction.SHIFT to icon(context, R.drawable.kb_ic_shift),
        ControlAction.BACKSPACE to icon(context, R.drawable.kb_ic_backspace),
        ControlAction.ENTER to icon(context, R.drawable.kb_ic_enter),
        ControlAction.SWITCH_LANGUAGE to icon(context, R.drawable.kb_ic_language),
    )

    private val labels: Map<ControlAction, String> = mapOf(
        ControlAction.SHOW_LETTERS to context.getString(R.string.kb_label_letters),
        ControlAction.SHOW_SYMBOLS to context.getString(R.string.kb_label_symbols),
        ControlAction.SHOW_MORE_SYMBOLS to context.getString(R.string.kb_label_more_symbols),
    )

    init {
        applyTheme(theme)
    }

    /** Recolors every paint and icon in place; the caller redraws the view afterwards. */
    fun applyTheme(theme: ThemeMode) {
        val source = when (theme) {
            ThemeMode.SYSTEM -> context
            ThemeMode.LIGHT -> withNightMode(night = false)
            ThemeMode.DARK, ThemeMode.AMOLED -> withNightMode(night = true)
        }
        val amoled = theme == ThemeMode.AMOLED
        backgroundPaint.color = source.getColor(if (amoled) R.color.kb_amoled_background else R.color.kb_background)
        keyPaint.color = source.getColor(if (amoled) R.color.kb_amoled_key else R.color.kb_key)
        controlPaint.color = source.getColor(if (amoled) R.color.kb_amoled_control_key else R.color.kb_control_key)
        dividerPaint.color = source.getColor(if (amoled) R.color.kb_amoled_divider else R.color.kb_divider)
        pressedPaint.color = source.getColor(R.color.kb_key_pressed)
        previewPaint.color = source.getColor(R.color.kb_preview)
        textColor = source.getColor(R.color.kb_text)
        textPaints.forEach { it.color = textColor }
        icons.values.forEach { it.setTint(textColor) }
    }

    fun iconFor(action: ControlAction): Drawable? = icons[action]

    fun labelFor(action: ControlAction): String? = labels[action]

    /** A context whose resources use the light or the dark variant, whatever the phone is set to. */
    private fun withNightMode(night: Boolean): Context {
        val configuration = Configuration(resources.configuration)
        val mode = if (night) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        configuration.uiMode = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or mode
        return context.createConfigurationContext(configuration)
    }

    private fun fill(): Paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun textPaint(sizeRes: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = resources.getDimension(sizeRes)
        textAlign = Paint.Align.CENTER
        textPaints += this
    }

    /** Offset from a line's vertical center to the baseline that centers the text. */
    private fun baselineOffset(paint: Paint): Float = with(paint.fontMetrics) { -(ascent + descent) / 2f }

    private fun icon(context: Context, id: Int): Drawable =
        checkNotNull(context.getDrawable(id)) { "Missing drawable $id" }.mutate()
}
