package com.kboard.thekami.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kboard.thekami.R
import kotlinx.coroutines.delay

private const val HALF = 0.5f
private const val ORB_ALPHA = 0.38f
private const val DRIFT_MS = 14_000
private const val BLUR_MS = 1_200
private const val CHAR_DELAY_MS = 55L
private const val PUNCTUATION_PAUSE_MS = 260L
private const val LINE_PAUSE_MS = 520L
private const val DOT_HOLD_MS = 450L
private const val READY_PROGRESS = 0.9f
private const val GLYPH_SCALE = 0.22f
private const val CURSOR = "\u258C"

private class Orb(val x: Float, val y: Float, val radius: Float, val drift: Float)

private val ORBS = listOf(
    Orb(x = 0.18f, y = 0.2f, radius = 0.5f, drift = 0.08f),
    Orb(x = 0.85f, y = 0.45f, radius = 0.42f, drift = -0.06f),
    Orb(x = 0.35f, y = 0.85f, radius = 0.55f, drift = 0.05f),
)

private val ARROW_GLYPH = listOf(
    Offset(x = -1f, y = 0f),
    Offset(x = 1f, y = 0f),
    Offset(x = 0.35f, y = -0.65f),
    Offset(x = 1f, y = 0f),
    Offset(x = 0.35f, y = 0.65f),
)

private val CHECK_GLYPH = listOf(
    Offset(x = -0.8f, y = 0f),
    Offset(x = -0.25f, y = 0.55f),
    Offset(x = 0.8f, y = -0.55f),
)

/**
 * Soft colored orbs that drift slowly. They are sharp while the first words
 * are typed and blur into a glow once [blurred] turns true (Android 12+).
 */
@Composable
fun OnboardingBackground(blurred: Boolean) {
    val blurRadius by animateDpAsState(
        targetValue = if (blurred) dimensionResource(R.dimen.onb_blur) else 0.dp,
        animationSpec = tween(durationMillis = BLUR_MS),
        label = "orbBlur",
    )
    val colors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.secondary,
    )
    val drift by rememberInfiniteTransition(label = "orbDrift").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = DRIFT_MS, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "orbDriftValue",
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .blur(blurRadius)
            .drawBehind {
                ORBS.forEachIndexed { index, orb ->
                    val shift = (drift - HALF) * orb.drift * size.width
                    drawCircle(
                        color = colors[index].copy(alpha = ORB_ALPHA),
                        radius = size.minDimension * orb.radius,
                        center = Offset(size.width * orb.x + shift, size.height * orb.y),
                    )
                }
            },
    )
}

/** Types [lines] one letter at a time with a light tick per letter; [animate] false shows them at once. */
@Composable
fun Typewriter(lines: List<String>, animate: Boolean, onFinished: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val typed = remember { mutableStateListOf<String>().apply { if (!animate) addAll(lines) } }
    var typing by remember { mutableStateOf(animate) }
    LaunchedEffect(Unit) {
        if (animate) {
            lines.forEach { line ->
                typed.add("")
                val index = typed.lastIndex
                line.forEach { char ->
                    typed[index] = typed[index] + char
                    if (!char.isWhitespace()) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    delay(if (char == ',' || char == '.') PUNCTUATION_PAUSE_MS else CHAR_DELAY_MS)
                }
                delay(LINE_PAUSE_MS)
            }
            typing = false
        }
        onFinished()
    }
    Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium))) {
        typed.forEachIndexed { index, text ->
            val cursor = if (typing && index == typed.lastIndex) CURSOR else ""
            Text(
                text = text + cursor,
                style = if (index == 0) MaterialTheme.typography.displaySmall else MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

/**
 * The round next button. When [visible] turns true it pops up as a small dot,
 * then blooms into the full button with a stronger tick.
 */
@Composable
fun NextButton(visible: Boolean, enabled: Boolean, finish: Boolean, label: String, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val fullSize = dimensionResource(R.dimen.onb_button_size)
    val dot = dimensionResource(R.dimen.onb_dot_size).value
    val full = fullSize.value
    val strokeWidth = dimensionResource(R.dimen.onb_arrow_stroke)
    val extent = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            extent.animateTo(
                dot,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            )
            delay(DOT_HOLD_MS)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            extent.animateTo(
                full,
                spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
            )
        } else {
            extent.snapTo(0f)
        }
    }
    val progress = ((extent.value - dot) / (full - dot)).coerceIn(0f, 1f)
    val container by animateColorAsState(
        targetValue = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        label = "nextContainer",
    )
    val glyphColor = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    Box(modifier = Modifier.size(fullSize), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(extent.value.coerceAtLeast(0f).dp)
                .clip(CircleShape)
                .background(container)
                .clickable(
                    enabled = enabled && progress >= READY_PROGRESS,
                    onClickLabel = label,
                    role = Role.Button,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize().alpha(progress)) {
                drawGlyph(if (finish) CHECK_GLYPH else ARROW_GLYPH, glyphColor, strokeWidth.toPx())
            }
        }
    }
}

/** A row of dots; the one for [current] is stretched into a pill. */
@Composable
fun StepProgress(current: Int, total: Int) {
    val dot = dimensionResource(R.dimen.onb_progress_dot)
    val active = dimensionResource(R.dimen.onb_progress_active)
    Row(
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(total) { index ->
            val width by animateDpAsState(
                targetValue = if (index == current) active else dot,
                label = "progressWidth",
            )
            val color by animateColorAsState(
                targetValue = if (index <= current) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                label = "progressColor",
            )
            Box(
                modifier = Modifier
                    .height(dot)
                    .width(width)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

private fun DrawScope.drawGlyph(glyph: List<Offset>, color: Color, strokeWidth: Float) {
    val radius = size.minDimension * GLYPH_SCALE * 2f
    val path = Path()
    glyph.forEachIndexed { index, point ->
        val x = center.x + point.x * radius * HALF
        val y = center.y + point.y * radius * HALF
        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}
