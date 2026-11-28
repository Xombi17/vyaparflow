package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Choreographer
import android.view.Display
import android.view.FrameMetrics
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.TabularMonoCodeStyle
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs
import kotlin.math.roundToInt

private const val TAG = "DisplayPerfController"

/**
 * Adaptive High-Refresh-Rate & Frame Pacing Controller (60Hz / 90Hz / 120Hz / 144Hz+).
 *
 * Configures:
 * 1. Explicit Window hardware acceleration (`FLAG_HARDWARE_ACCELERATED`) for GPU RenderThread.
 * 2. Highest native-resolution `Display.Mode` (`preferredDisplayModeId` + `preferredRefreshRate`).
 * 3. Android 14+ touch frame-rate boost (`setFrameRateBoostOnTouchEnabled(true)`).
 * 4. Android 15+ Adaptive Refresh Rate (ARR) high-refresh frame pacing
 *    (`isFrameRatePowerSavingsBalanced = false` + `REQUESTED_FRAME_RATE_CATEGORY_HIGH`).
 * 5. Live `DisplayManager.DisplayListener` re-negotiation for foldables & dynamic refresh switching.
 */
object DisplayPerformanceController {

    fun enableMaxRefreshRate(activity: Activity): Float {
        return configureHighRefreshAndFramePacing(activity)
    }

    fun configureHighRefreshAndFramePacing(activity: Activity): Float {
        return try {
            val window = activity.window ?: return 60f

            // 1. Guarantee GPU-backed hardware acceleration on the Activity window
            window.setFlags(
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
            )

            val display = getActiveDisplay(activity) ?: return 60f
            val currentMode = display.mode
            val supportedModes = display.supportedModes.orEmpty()

            // Pick highest refresh rate matching current physical display resolution (avoids scaling blur)
            val bestMode = supportedModes
                .filter { mode ->
                    mode.physicalWidth == currentMode.physicalWidth &&
                        mode.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: supportedModes.maxByOrNull { it.refreshRate }
                ?: currentMode

            val attrs = window.attributes
            var changed = false
            if (attrs.preferredDisplayModeId != bestMode.modeId) {
                attrs.preferredDisplayModeId = bestMode.modeId
                changed = true
            }
            if (attrs.preferredRefreshRate != bestMode.refreshRate) {
                attrs.preferredRefreshRate = bestMode.refreshRate
                changed = true
            }
            if (changed) {
                window.attributes = attrs
            }

            // 2. Android 14+ (API 34+): Immediate touch boost to peak display refresh rate
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                runCatching { window.setFrameRateBoostOnTouchEnabled(true) }
            }

            // 3. Android 15+ (API 35+): Disable aggressive ARR power-saving down-throttling & request HIGH frame pacing
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                runCatching { window.isFrameRatePowerSavingsBalanced = false }
                runCatching {
                    window.decorView.requestedFrameRate = View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
                }
            }

            Log.i(
                TAG,
                "Configured 120Hz+ pacing: modeId=${bestMode.modeId} (${bestMode.physicalWidth}x${bestMode.physicalHeight} @ ${bestMode.refreshRate}Hz, hwAccel=${window.decorView.isHardwareAccelerated})"
            )
            bestMode.refreshRate
        } catch (e: Exception) {
            Log.w(TAG, "High-refresh frame pacing negotiation fallback to system default", e)
            60f
        }
    }

    /**
     * Registers a lightweight DisplayListener so foldables or external displays automatically
     * re-lock to the highest native refresh rate whenever display configuration changes.
     */
    fun registerDisplayModeListener(activity: Activity): DisplayManager.DisplayListener? {
        val displayManager = activity.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager ?: return null
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) {
                configureHighRefreshAndFramePacing(activity)
            }

            override fun onDisplayRemoved(displayId: Int) = Unit

            override fun onDisplayChanged(displayId: Int) {
                val activeId = getActiveDisplay(activity)?.displayId
                if (activeId == null || activeId == displayId) {
                    configureHighRefreshAndFramePacing(activity)
                }
            }
        }
        displayManager.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
        return listener
    }

    fun unregisterDisplayModeListener(activity: Activity, listener: DisplayManager.DisplayListener?) {
        if (listener == null) return
        val displayManager = activity.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager ?: return
        runCatching { displayManager.unregisterDisplayListener(listener) }
    }

    fun getCurrentRefreshRateHz(context: Context): Float {
        val activity = context.findActivity() ?: return 60f
        return try {
            getActiveDisplay(activity)?.refreshRate ?: 60f
        } catch (_: Exception) {
            60f
        }
    }

    @Suppress("DEPRECATION")
    private fun getActiveDisplay(activity: Activity): Display? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            (activity.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay
        }
    }

    internal tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}

/**
 * Root Compose Hardware Acceleration & Frame Pacing Effect.
 * Attaches to the Compose root AndroidView to ensure:
 *  - Hardware-accelerated RenderNode rendering (never software layer fallback).
 *  - Android 15+ (API 35+) `REQUESTED_FRAME_RATE_CATEGORY_HIGH` hint for smooth 120Hz+ Compose frames.
 */
@Composable
fun HighRefreshFramePacingEffect() {
    val view = LocalView.current
    DisposableEffect(view) {
        if (view.layerType == View.LAYER_TYPE_SOFTWARE) {
            view.setLayerType(View.LAYER_TYPE_NONE, null)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            runCatching {
                view.requestedFrameRate = View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
            }
        }
        onDispose {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                runCatching {
                    view.requestedFrameRate = View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT
                }
            }
        }
    }
}

/**
 * Android 15+ Adaptive Refresh Rate (ARR) Scroll Velocity Reporter for Jetpack Compose LazyLists.
 * Uses `snapshotFlow` inside `LaunchedEffect` so scroll start/stop NEVER recomposes the host Composable!
 */
@Composable
fun ArrScrollVelocityEffect(listState: LazyListState) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
    val view = LocalView.current

    LaunchedEffect(listState, view) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collectLatest { isScrolling ->
                if (!isScrolling) return@collectLatest
                var prevTimeNs = 0L
                var prevIndex = listState.firstVisibleItemIndex
                var prevOffset = listState.firstVisibleItemScrollOffset

                while (listState.isScrollInProgress) {
                    withFrameNanos { frameTimeNs ->
                        val curIndex = listState.firstVisibleItemIndex
                        val curOffset = listState.firstVisibleItemScrollOffset
                        if (prevTimeNs != 0L) {
                            val dtSec = ((frameTimeNs - prevTimeNs) / 1_000_000_000f).coerceAtLeast(0.001f)
                            val approxDeltaPx = abs((curIndex - prevIndex) * 240 + (curOffset - prevOffset)).toFloat()
                            val velocityPxPerSec = (approxDeltaPx / dtSec).coerceAtLeast(1200f)
                            runCatching {
                                view.frameContentVelocity = velocityPxPerSec
                            }
                        }
                        prevTimeNs = frameTimeNs
                        prevIndex = curIndex
                        prevOffset = curOffset
                    }
                }
            }
    }
}

/**
 * Lightweight Choreographer + Hardware FrameMetrics real-time FPS, VSYNC Frame Time & Jank HUD.
 * Only registers callbacks when [visible] is true (0% overhead when hidden) and updates Compose state
 * at most once every 350ms so the HUD itself never causes per-frame recompositions.
 */
@Composable
fun LiveFpsHudOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    if (!visible) return

    val context = LocalContext.current
    val view = LocalView.current
    val hwAccelerated = remember(view) { view.isHardwareAccelerated }
    val displayHz = remember(context) {
        DisplayPerformanceController.getCurrentRefreshRateHz(context).roundToInt().coerceAtLeast(60)
    }
    var currentFps by remember { mutableIntStateOf(displayHz) }
    var avgFrameMs by remember { mutableFloatStateOf(1000f / displayHz) }
    var jankPercent by remember { mutableIntStateOf(0) }

    DisposableEffect(context, displayHz) {
        val choreographer = Choreographer.getInstance()
        val budgetNs = (1_000_000_000.0 / displayHz.coerceAtLeast(60)) * 1.25
        var windowStartNs = 0L
        var lastFrameNs = 0L
        var framesInWindow = 0
        var jankFramesInWindow = 0
        var accumulatedDeltaNs = 0L
        var smoothedGpuMs = 1000f / displayHz

        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (windowStartNs == 0L) {
                    windowStartNs = frameTimeNanos
                    lastFrameNs = frameTimeNanos
                } else {
                    val deltaNs = (frameTimeNanos - lastFrameNs).coerceAtLeast(1L)
                    lastFrameNs = frameTimeNanos
                    framesInWindow++
                    accumulatedDeltaNs += deltaNs
                    if (deltaNs > budgetNs) {
                        jankFramesInWindow++
                    }

                    val elapsedNs = frameTimeNanos - windowStartNs
                    if (elapsedNs >= 350_000_000L && framesInWindow > 0) {
                        val fps = (framesInWindow * 1_000_000_000.0 / elapsedNs).roundToInt()
                            .coerceIn(1, displayHz.coerceAtLeast(144))
                        val frameMs = ((accumulatedDeltaNs / framesInWindow.toDouble()) / 1_000_000.0).toFloat()
                        val jankPct = ((jankFramesInWindow * 100f) / framesInWindow).roundToInt().coerceIn(0, 100)
                        currentFps = fps
                        avgFrameMs = (frameMs * 0.65f) + (smoothedGpuMs * 0.35f)
                        jankPercent = jankPct
                        windowStartNs = frameTimeNanos
                        framesInWindow = 0
                        jankFramesInWindow = 0
                        accumulatedDeltaNs = 0L
                    }
                }
                choreographer.postFrameCallback(this)
            }
        }
        choreographer.postFrameCallback(callback)

        val activity = with(DisplayPerformanceController) { context.findActivity() }
        val metricsWindow = activity?.window
        val metricsListener = Window.OnFrameMetricsAvailableListener { _, frameMetrics, _ ->
            val totalNs = frameMetrics.getMetric(FrameMetrics.TOTAL_DURATION)
            if (totalNs > 0L) {
                val gpuFrameMs = totalNs / 1_000_000f
                // Accumulate into plain Float (zero Compose state mutation at 120Hz!)
                smoothedGpuMs = (smoothedGpuMs * 0.8f) + (gpuFrameMs * 0.2f)
            }
        }
        if (metricsWindow != null) {
            runCatching {
                metricsWindow.addOnFrameMetricsAvailableListener(metricsListener, Handler(Looper.getMainLooper()))
            }
        }

        onDispose {
            choreographer.removeFrameCallback(callback)
            if (metricsWindow != null) {
                runCatching { metricsWindow.removeOnFrameMetricsAvailableListener(metricsListener) }
            }
        }
    }

    val statusDotColor = when {
        currentFps >= (displayHz * 0.82f) && jankPercent <= 5 -> Color(0xFF4ADE80)
        currentFps >= 48 -> Color(0xFFFBBF24)
        else -> Color(0xFFF87171)
    }

    Row(
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 6.dp, end = 12.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xD90A1613))
            .border(1.dp, statusDotColor.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("live_fps_hud_badge"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(statusDotColor)
        )
        val hwTag = if (hwAccelerated) "GPU" else "SW"
        Text(
            text = "$currentFps FPS • ${displayHz}Hz • ${String.format("%.1f", avgFrameMs)}ms • $hwTag",
            style = TabularMonoCodeStyle.copy(fontSize = 10.sp, lineHeight = 13.sp),
            color = Color(0xFFE7F7F0),
            fontWeight = FontWeight.Bold
        )
    }
}
