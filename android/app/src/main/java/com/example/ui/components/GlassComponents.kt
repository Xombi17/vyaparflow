package com.example.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import com.example.R
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.LocalVyaparGlass
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.SaffronBright
import com.example.ui.theme.SaffronPrimary
import com.example.util.GstInvoicePdfGenerator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

enum class VoiceHapticEvent {
    START,
    PAUSE,
    COMPLETE,
    REJECT
}

object VyaparHaptics {
    /**
     * Maps semantic voice lifecycle events to crisp Android [HapticFeedbackConstants]
     * with clean API-level fallbacks so mid-range devices (ERM & LRA motors) deliver
     * distinct tactile confirmation without requiring raw Vibrator permissions.
     */
    fun resolveVoiceHapticConstant(
        event: VoiceHapticEvent,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): Int = when (event) {
        VoiceHapticEvent.START -> when {
            sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> HapticFeedbackConstants.TOGGLE_ON
            sdkInt >= Build.VERSION_CODES.R -> HapticFeedbackConstants.GESTURE_START
            else -> HapticFeedbackConstants.VIRTUAL_KEY
        }
        VoiceHapticEvent.PAUSE -> when {
            sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> HapticFeedbackConstants.TOGGLE_OFF
            sdkInt >= Build.VERSION_CODES.R -> HapticFeedbackConstants.GESTURE_END
            else -> HapticFeedbackConstants.CLOCK_TICK
        }
        VoiceHapticEvent.COMPLETE -> when {
            sdkInt >= Build.VERSION_CODES.R -> HapticFeedbackConstants.CONFIRM
            else -> HapticFeedbackConstants.CONTEXT_CLICK
        }
        VoiceHapticEvent.REJECT -> when {
            sdkInt >= Build.VERSION_CODES.R -> HapticFeedbackConstants.REJECT
            else -> HapticFeedbackConstants.LONG_PRESS
        }
    }

    fun voiceStart(view: View) {
        view.performHapticFeedback(resolveVoiceHapticConstant(VoiceHapticEvent.START))
    }

    fun voicePause(view: View) {
        view.performHapticFeedback(resolveVoiceHapticConstant(VoiceHapticEvent.PAUSE))
    }

    fun voiceComplete(view: View) {
        view.performHapticFeedback(resolveVoiceHapticConstant(VoiceHapticEvent.COMPLETE))
    }

    fun voiceReject(view: View) {
        view.performHapticFeedback(resolveVoiceHapticConstant(VoiceHapticEvent.REJECT))
    }

    fun tap(view: View) {
        val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            HapticFeedbackConstants.TEXT_HANDLE_MOVE
        } else {
            HapticFeedbackConstants.KEYBOARD_TAP
        }
        view.performHapticFeedback(flag)
    }

    fun confirm(view: View) {
        view.performHapticFeedback(resolveVoiceHapticConstant(VoiceHapticEvent.COMPLETE))
    }

    fun heavy(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
}

/**
 * 120FPS+ Zero-Subcomposition GPU Press Scale Modifier implemented via Modifier.Node.
 * Eliminates legacy Modifier.composed overhead and animates scale purely inside a GPU
 * RenderNode layer (`placeWithLayer`) on the RenderThread without triggering recomposition.
 */
fun Modifier.springPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f
): Modifier = this then SpringPressScaleElement(interactionSource, pressedScale)

private data class SpringPressScaleElement(
    val interactionSource: MutableInteractionSource,
    val pressedScale: Float
) : ModifierNodeElement<SpringPressScaleNode>() {
    override fun create(): SpringPressScaleNode = SpringPressScaleNode(interactionSource, pressedScale)

    override fun update(node: SpringPressScaleNode) {
        node.pressedScale = pressedScale
        node.updateInteractionSource(interactionSource)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "springPressScale"
        properties["pressedScale"] = pressedScale
    }
}

private class SpringPressScaleNode(
    private var interactionSource: MutableInteractionSource,
    var pressedScale: Float
) : Modifier.Node(), LayoutModifierNode {
    private val scale = Animatable(1f)
    private var collectJob: Job? = null
    private var animateJob: Job? = null

    override fun onAttach() {
        startCollecting()
    }

    override fun onDetach() {
        collectJob?.cancel()
        animateJob?.cancel()
        collectJob = null
        animateJob = null
    }

    fun updateInteractionSource(newSource: MutableInteractionSource) {
        if (interactionSource != newSource) {
            interactionSource = newSource
            if (isAttached) {
                startCollecting()
            }
        }
    }

    private fun startCollecting() {
        collectJob?.cancel()
        collectJob = coroutineScope.launch {
            var activePressCount = 0
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> activePressCount++
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        activePressCount = (activePressCount - 1).coerceAtLeast(0)
                    }
                }
                val target = if (activePressCount > 0) pressedScale else 1f
                animateJob?.cancel()
                animateJob = coroutineScope.launch {
                    scale.animateTo(
                        targetValue = target,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessHigh
                        )
                    )
                }
            }
        }
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            val s = scale.value
            if (s == 1f) {
                placeable.place(0, 0)
            } else {
                placeable.placeWithLayer(0, 0) {
                    scaleX = s
                    scaleY = s
                }
            }
        }
    }
}

/**
 * 120 FPS Single-Pass GPU Aurora Mesh Backdrop.
 * Uses smooth multi-stop radial gradients cached ONCE per size/theme in `drawWithCache`
 * without any full-screen RenderEffect Gaussian blur or Offscreen FBO texture allocation.
 */
@Composable
fun AmbientGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalVyaparGlass.current
    val baseColor = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height

                    fun softAuroraBrush(color: Color, center: Offset, radius: Float): Brush =
                        Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to color,
                                0.42f to color.copy(alpha = color.alpha * 0.55f),
                                0.76f to color.copy(alpha = color.alpha * 0.16f),
                                1.0f to Color.Transparent
                            ),
                            center = center,
                            radius = radius
                        )

                    val blob1Center = Offset(w * 0.12f, h * 0.08f)
                    val blob1Radius = w * 0.86f
                    val blob1 = softAuroraBrush(glass.ambientBlobPrimary, blob1Center, blob1Radius)

                    val blob2Center = Offset(w * 0.94f, h * 0.25f)
                    val blob2Radius = w * 0.80f
                    val blob2 = softAuroraBrush(glass.ambientBlobSecondary, blob2Center, blob2Radius)

                    val blob3Center = Offset(w * 0.18f, h * 0.66f)
                    val blob3Radius = w * 0.84f
                    val blob3 = softAuroraBrush(glass.ambientBlobTertiary, blob3Center, blob3Radius)

                    val blob4Center = Offset(w * 0.86f, h * 0.88f)
                    val blob4Radius = w * 0.78f
                    val blob4 = softAuroraBrush(
                        glass.ambientBlobPrimary.copy(alpha = glass.ambientBlobPrimary.alpha * 0.85f),
                        blob4Center,
                        blob4Radius
                    )

                    onDrawBehind {
                        drawCircle(brush = blob1, radius = blob1Radius, center = blob1Center)
                        drawCircle(brush = blob2, radius = blob2Radius, center = blob2Center)
                        drawCircle(brush = blob3, radius = blob3Radius, center = blob3Center)
                        drawCircle(brush = blob4, radius = blob4Radius, center = blob4Center)
                    }
                }
        )
        content()
    }
}

/**
 * Liquid Bharat Frosted Glass Card with cached brushes (0 per-frame allocations)
 * and a luminous top-edge specular gloss highlight.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    borderAccent: Color? = null,
    contentPadding: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalVyaparGlass.current

    val borderBrush = remember(glass.glassBorderHighlight, glass.glassBorderBase, borderAccent) {
        if (borderAccent != null) {
            Brush.verticalGradient(
                colors = listOf(
                    borderAccent.copy(alpha = 0.78f),
                    borderAccent.copy(alpha = 0.24f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    glass.glassBorderHighlight,
                    glass.glassBorderBase
                )
            )
        }
    }

    val surfaceBrush = remember(glass.glassSurfaceTop, glass.glassSurfaceBottom) {
        Brush.verticalGradient(
            colors = listOf(
                glass.glassSurfaceTop,
                glass.glassSurfaceBottom
            )
        )
    }

    val topSpecularColor = remember(glass.isDark) {
        if (glass.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.72f)
    }

    val interactiveModifier = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Modifier
            .springPressScale(interactionSource, pressedScale = 0.98f)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
    } else {
        Modifier.clip(shape)
    }

    Box(
        modifier = modifier
            .then(interactiveModifier)
            .background(surfaceBrush, shape)
            .drawBehind {
                // Crisp frosted-glass top specular sheen strip
                drawRect(
                    color = topSpecularColor,
                    topLeft = Offset.Zero,
                    size = Size(size.width, 1.5.dp.toPx())
                )
            }
            .border(width = 1.dp, brush = borderBrush, shape = shape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun AnimatedInrText(
    targetAmount: Double,
    style: TextStyle,
    color: Color,
    fontWeight: FontWeight = FontWeight.Bold,
    maxLines: Int = 1,
    modifier: Modifier = Modifier
) {
    val animatedValue by animateFloatAsState(
        targetValue = targetAmount.toFloat(),
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "animatedInr"
    )
    Text(
        text = GstInvoicePdfGenerator.formatInr(animatedValue.toDouble()),
        style = style,
        color = color,
        fontWeight = fontWeight,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun AnimatedIntText(
    targetValue: Int,
    prefix: String = "",
    suffix: String = "",
    style: TextStyle,
    color: Color,
    fontWeight: FontWeight = FontWeight.Bold,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(
        targetValue = targetValue.toFloat(),
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "animatedInt"
    )
    Text(
        text = "$prefix${animated.toInt()}$suffix",
        style = style,
        color = color,
        fontWeight = fontWeight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * 120 FPS Zero-Recomposition Audio Waveform Equalizer.
 * Completely pauses infinite animations when idle (0% idle CPU/recomposition),
 * and reads animated State<Float> exclusively inside the Canvas DrawScope when active.
 */
@Composable
fun VoiceWaveformEqualizer(
    listening: Boolean,
    speaking: Boolean,
    processing: Boolean,
    rmsDbFlow: StateFlow<Float>? = null,
    barCount: Int = 9,
    modifier: Modifier = Modifier
) {
    val isActive = listening || speaking || processing

    val phaseState: State<Float>? = if (isActive) {
        val infiniteTransition = rememberInfiniteTransition(label = "voiceEqWave")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when {
                        listening -> 580
                        speaking -> 740
                        else -> 880
                    },
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "eqPhase"
        )
    } else {
        null
    }

    // Collect high-frequency RMS ONLY inside this isolated leaf while actively listening
    val liveRms = if (listening && rmsDbFlow != null) {
        rmsDbFlow.collectAsStateWithLifecycle().value
    } else {
        0f
    }

    val smoothedRmsState: State<Float> = animateFloatAsState(
        targetValue = if (listening) (liveRms / 10f).coerceIn(0.16f, 1f) else 0.16f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "smoothedRms"
    )

    val activeColor = when {
        listening -> SaffronBright
        speaking -> Color(0xFF7BE8B8)
        processing -> Color(0xFFFFD382)
        else -> Color.White.copy(alpha = 0.34f)
    }

    Canvas(
        modifier = modifier
            .width(126.dp)
            .height(26.dp)
            .graphicsLayer()
    ) {
        val barWidth = 5.dp.toPx()
        val gap = (size.width - barWidth * barCount) / (barCount - 1).coerceAtLeast(1)
        val centerIdx = (barCount - 1) / 2f
        val currentPhase = phaseState?.value ?: 0f
        val currentRms = smoothedRmsState.value

        for (i in 0 until barCount) {
            val distanceFactor = 1f - (abs(i - centerIdx) / (centerIdx + 1f)) * 0.45f
            val level = if (isActive) {
                val wave = ((sin(currentPhase + i * 0.72f) + 1f) / 2f)
                when {
                    listening -> (0.24f + currentRms * 0.76f * (0.45f + 0.55f * wave)) * distanceFactor
                    speaking -> (0.28f + 0.72f * wave) * distanceFactor
                    else -> (0.24f + 0.50f * wave) * distanceFactor
                }
            } else {
                // Static crisp idle signature wave (0 CPU cost while scrolling)
                (0.20f + 0.18f * distanceFactor)
            }.coerceIn(0.16f, 1f)

            val barHeight = size.height * level
            val x = i * (barWidth + gap)
            val y = (size.height - barHeight) / 2f

            drawRoundRect(
                color = activeColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Immutable
data class FloatingDockTab(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0
)

/**
 * Floating Liquid Glass Pill Bottom Navigation Dock.
 * Floats cleanly above the system navigation bar with specular glass border,
 * soft ambient shadow, animated active capsule pill, and 48dp accessible touch targets.
 */
@Composable
fun FloatingGlassBottomDock(
    tabs: List<FloatingDockTab>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalVyaparGlass.current
    val dockShape = RoundedCornerShape(28.dp)

    val dockBorder = remember(glass.glassBorderHighlight, glass.glassBorderBase) {
        Brush.verticalGradient(
            colors = listOf(glass.glassBorderHighlight, glass.glassBorderBase)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .shadow(
                    elevation = if (glass.isDark) 18.dp else 14.dp,
                    shape = dockShape,
                    ambientColor = EmeraldDeep.copy(alpha = 0.28f),
                    spotColor = EmeraldDeep.copy(alpha = 0.28f)
                )
                .clip(dockShape)
                .background(glass.navGlassBg)
                .border(1.2.dp, dockBorder, dockShape)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == selectedIndex
                val interactionSource = remember { MutableInteractionSource() }
                val capsuleBgState = animateColorAsState(
                    targetValue = if (selected) {
                        if (glass.isDark) glass.accentEmerald.copy(alpha = 0.22f) else EmeraldDeep
                    } else {
                        Color.Transparent
                    },
                    animationSpec = tween(180),
                    label = "dockCapsuleBg"
                )
                val contentTint by animateColorAsState(
                    targetValue = if (selected) {
                        if (glass.isDark) glass.accentEmerald else Color.White
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(180),
                    label = "dockContentTint"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .springPressScale(interactionSource, pressedScale = 0.94f)
                        .clip(RoundedCornerShape(22.dp))
                        .drawBehind {
                            drawRect(color = capsuleBgState.value)
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(),
                            onClick = { onSelectTab(index) }
                        )
                        .testTag("nav_${tab.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                        if (tab.badgeCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = SaffronPrimary,
                                        contentColor = Color.White
                                    ) {
                                        Text(tab.badgeCount.toString())
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = tab.label,
                                    tint = contentTint,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = contentTint,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentTint,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Floating Live Soundbox Speaking Pill that rises smoothly above the dock
 * whenever TTS is actively speaking, with live GPU waveform & 1-tap Stop.
 */
@Composable
fun LiveSoundboxSpeakingPill(
    speaking: Boolean,
    personaName: String,
    onStopSpeaking: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = speaking,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(180)),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(160)),
        modifier = modifier
            .padding(horizontal = 18.dp, vertical = 6.dp)
    ) {
        Surface(
            color = Color(0xEB10241E),
            shape = CircleShape,
            shadowElevation = 10.dp,
            modifier = Modifier
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFF7BE8B8), SaffronBright.copy(alpha = 0.7f))
                    ),
                    shape = CircleShape
                )
                .testTag("live_soundbox_pill")
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    tint = Color(0xFF7BE8B8),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "$personaName Soundbox",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                VoiceWaveformEqualizer(
                    listening = false,
                    speaking = true,
                    processing = false,
                    barCount = 6,
                    modifier = Modifier
                        .width(56.dp)
                        .height(18.dp)
                )
                Surface(
                    color = SaffronPrimary,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onStopSpeaking)
                        .testTag("stop_soundbox_pill_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = stringResource(R.string.cd_stop_soundbox),
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

enum class AlertBannerCategory {
    ORDER,
    PAYMENT,
    LOW_STOCK
}

@Immutable
data class LiveAlertBannerState(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val subtitle: String,
    val category: AlertBannerCategory,
    val actionLabel: String? = null,
    val targetTabIndex: Int? = null
)

@Composable
fun InAppGlassAlertBanner(
    alert: LiveAlertBannerState?,
    onActionClick: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = alert != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(220)),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(180)),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        val current = alert ?: return@AnimatedVisibility
        val accent = when (current.category) {
            AlertBannerCategory.ORDER -> SaffronPrimary
            AlertBannerCategory.PAYMENT -> EmeraldVerified
            AlertBannerCategory.LOW_STOCK -> MarigoldGold
        }
        val icon = when (current.category) {
            AlertBannerCategory.ORDER -> Icons.Filled.NotificationsActive
            AlertBannerCategory.PAYMENT -> Icons.Filled.Payments
            AlertBannerCategory.LOW_STOCK -> Icons.Filled.WarningAmber
        }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                color = Color(0xF2122620),
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .border(
                        width = 1.2.dp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(accent.copy(alpha = 0.85f), Color.White.copy(alpha = 0.25f))
                        ),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .testTag("in_app_glass_alert_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = current.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD5E6DF),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (current.actionLabel != null && current.targetTabIndex != null) {
                        Surface(
                            color = accent,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onActionClick(current.targetTabIndex)
                                    onDismiss()
                                }
                        ) {
                            Text(
                                text = current.actionLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close_banner),
                            tint = Color(0xFFB5CEC4),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
