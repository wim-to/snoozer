package to.wim.snoozer.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.currentCoroutineContext
import to.wim.snoozer.R
import to.wim.snoozer.ui.theme.Motion
import kotlin.math.roundToInt

val SnoozeToggleSize: Dp = 232.dp

private const val ROTATION_PERIOD_MS = 60_000
private const val BREATH_HALF_CYCLE_MS = 2_600
private const val BREATH_SCALE = 1.03f

/** Keeps the label inside the clover's notches in every position it turns through. */
private const val LABEL_INSET = 0.155f

/** False once animations are switched off for the phone. A loop would then race through a step per frame. */
private suspend fun animationsOn(): Boolean = currentCoroutineContext()[MotionDurationScale]?.scaleFactor != 0f

/**
 * The big snooze switch: a Material 3 Expressive cookie shape that morphs into a slowly turning
 * flower while snoozing. It shows the action a tap performs ("Snooze" / "Unsnooze") and gently
 * "breathes" while snoozing is active. [stateSnoozed] is what screen readers hear: without access the
 * toggle looks off, but notifications can still be snoozed.
 */
@Composable
fun SnoozeToggle(
    snoozed: Boolean,
    enabled: Boolean,
    animate: Boolean,
    onSnoozeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = SnoozeToggleSize,
    stateSnoozed: Boolean = snoozed,
) {
    val small = size < SnoozeToggleSize
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val containerColor by animateColorAsState(
        targetValue =
            when {
                !enabled -> colors.onSurface.copy(alpha = 0.10f)
                snoozed -> colors.primary
                else -> colors.secondaryContainer
            },
        animationSpec = motion.defaultEffectsSpec(),
        label = "toggle-container",
    )
    val contentColor by animateColorAsState(
        targetValue =
            when {
                !enabled -> colors.onSurface.copy(alpha = 0.38f)
                snoozed -> colors.onPrimary
                else -> colors.primary
            },
        animationSpec = motion.defaultEffectsSpec(),
        label = "toggle-content",
    )

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "toggle-press",
    )
    // Animated values below are read inside graphicsLayer {} (layer phase), not during
    // composition, so the running animations never recompose the toggle's content.
    val breath = remember { Animatable(1f) }
    val settleSpec = motion.slowSpatialSpec<Float>()
    LaunchedEffect(snoozed, enabled, animate) {
        if (snoozed && enabled && animate) {
            while (animationsOn()) {
                breath.animateTo(BREATH_SCALE, tween(BREATH_HALF_CYCLE_MS, easing = FastOutSlowInEasing))
                breath.animateTo(1f, tween(BREATH_HALF_CYCLE_MS, easing = FastOutSlowInEasing))
            }
        } else {
            // Eases back from wherever it was; dropping the scale at once showed as a jump.
            breath.animateTo(1f, settleSpec)
        }
    }

    // Expressive morph: cookie when awake, flower while snoozing.
    val morphProgress =
        animateFloatAsState(
            targetValue = if (snoozed && enabled) 1f else 0f,
            animationSpec = motion.slowSpatialSpec(),
            label = "toggle-morph",
        )
    // While snoozing the shape turns very slowly; when woken it settles on a resting angle.
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(snoozed, enabled, animate) {
        if (snoozed && enabled && animate) {
            while (animationsOn()) {
                rotation.animateTo(rotation.value + 360f, tween(ROTATION_PERIOD_MS, easing = LinearEasing))
                rotation.snapTo(rotation.value % 360f)
            }
        } else {
            val step = ExpressiveShapes.COOKIE_SYMMETRY_DEGREES
            rotation.animateTo((rotation.value / step).roundToInt() * step, settleSpec)
            rotation.snapTo(rotation.value % 360f)
        }
    }
    val stateText = stringResource(if (stateSnoozed) R.string.state_snoozed else R.string.state_not_snoozed)

    Box(
        modifier =
            modifier
                .size(size)
                .graphicsLayer {
                    val scale = pressScale * breath.value
                    scaleX = scale
                    scaleY = scale
                    shape = MorphShape(ExpressiveShapes.CookieToFlower, morphProgress.value, rotation.value)
                    clip = true
                }.background(containerColor)
                .drawWithContent {
                    drawContent()
                    // Keyboard focus: Material's faint tint is hard to see on a shape this big. Half of
                    // the line falls outside the shape and is clipped.
                    if (focused) {
                        val edge = MorphShape(ExpressiveShapes.CookieToFlower, morphProgress.value, rotation.value)
                        drawOutline(edge.createOutline(this.size, layoutDirection, this), contentColor, style = Stroke(8.dp.toPx()))
                    }
                }
                .toggleable(
                    value = snoozed,
                    interactionSource = interactionSource,
                    indication = ripple(),
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = onSnoozeChange,
                ).semantics { stateDescription = stateText },
        contentAlignment = Alignment.Center,
    ) {
        // The bell and the label change together, along with the status text below the toggle.
        AnimatedContent(snoozed, transitionSpec = { Motion.fadeThrough() }, label = "toggle-label") { showSnoozed ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    painter = painterResource(if (showSnoozed) R.drawable.ic_notifications_paused else R.drawable.ic_notifications),
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(if (small) 48.dp else 72.dp),
                )
                val labelStyle = if (small) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall
                Text(
                    text = stringResource(if (showSnoozed) R.string.toggle_unsnooze else R.string.toggle_snooze),
                    style = labelStyle,
                    // Large text shrinks to fit rather than running over the edge of the shape.
                    autoSize = TextAutoSize.StepBased(minFontSize = 10.sp / LocalDensity.current.fontScale, maxFontSize = labelStyle.fontSize),
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = size * LABEL_INSET),
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
