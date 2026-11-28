package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.VoiceDialect
import com.example.ui.components.VyaparHaptics
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.SaffronBright
import com.example.ui.theme.SaffronPrimary
import com.example.util.KineticAudioEngine
import com.example.util.VoiceSpeechController
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen 120 FPS Viral-Reel Kinetic Motion-Design Demo Video Player for VyaparFlow.
 * Synchronizes:
 * - Frame-accurate 120Hz `withFrameNanos` timeline across 6 punchy chapters
 * - Real-time 124 BPM procedural kinetic BGM + entry/mid/late scene SFX (`KineticAudioEngine`)
 * - Sidechain-ducked Voiceover narration (`VoiceSpeechController`)
 * - 1-tap Midnight Neon / Studio Light reel visual theme toggle
 * - Clean Stage Mode for watermark-free Android screen recording
 */
@Composable
fun KineticDemoReelOverlay(
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val view = LocalView.current
    val chapters = VYAPAR_DEMO_CHAPTERS

    val audioEngine = remember { KineticAudioEngine() }
    val narrator = remember(context.applicationContext) {
        VoiceSpeechController(context.applicationContext)
    }
    val beatPulse by audioEngine.beatPulse.collectAsStateWithLifecycle()
    val narratorState by narrator.state.collectAsStateWithLifecycle()

    var currentChapterIndex by remember { mutableIntStateOf(0) }
    var chapterProgress by remember { mutableFloatStateOf(0f) }
    var isPlaying by remember { mutableStateOf(true) }
    var bgmEnabled by remember { mutableStateOf(true) }
    var voiceoverEnabled by remember { mutableStateOf(true) }
    var cleanStageMode by remember { mutableStateOf(false) }
    var reelTheme by remember { mutableStateOf(ReelVisualTheme.MIDNIGHT_NEON) }
    var midSfxFiredForChapter by remember { mutableIntStateOf(-1) }
    var lateSfxFiredForChapter by remember { mutableIntStateOf(-1) }
    var globalTimeSec by remember { mutableFloatStateOf(0f) }

    val activeChapter = chapters[currentChapterIndex.coerceIn(0, chapters.lastIndex)]
    val isLight = reelTheme == ReelVisualTheme.STUDIO_IVORY
    val chromeInk = if (isLight) Color(0xFF0E1B18) else Color.White

    DisposableEffect(audioEngine, narrator) {
        audioEngine.start()
        onDispose {
            audioEngine.release()
            narrator.release()
        }
    }

    LaunchedEffect(narratorState.speaking) {
        audioEngine.setVoiceoverActive(narratorState.speaking)
    }

    LaunchedEffect(bgmEnabled) {
        audioEngine.setBgmEnabled(bgmEnabled)
    }

    LaunchedEffect(isPlaying) {
        audioEngine.setPaused(!isPlaying)
        if (!isPlaying) narrator.stopSpeaking()
    }

    LaunchedEffect(currentChapterIndex, isPlaying, voiceoverEnabled) {
        if (!isPlaying) return@LaunchedEffect
        val ch = chapters[currentChapterIndex]
        audioEngine.playSfx(ch.entrySfx)
        VyaparHaptics.tap(view)
        if (voiceoverEnabled) {
            narrator.speak(
                text = ch.voiceoverScript,
                dialect = VoiceDialect.ENGLISH_IN
            )
        } else {
            narrator.stopSpeaking()
        }
    }

    LaunchedEffect(isPlaying, currentChapterIndex) {
        var lastNanos = 0L
        while (isPlaying) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                    return@withFrameNanos
                }
                val dtMs = ((frameNanos - lastNanos) / 1_000_000.0).coerceIn(0.0, 64.0)
                lastNanos = frameNanos
                globalTimeSec += (dtMs / 1000.0).toFloat()

                val ch = chapters[currentChapterIndex]
                val nextProgress = chapterProgress + (dtMs / ch.durationMs.toDouble()).toFloat()

                if (ch.midSfx != null && nextProgress >= ch.midSfxAt && midSfxFiredForChapter != currentChapterIndex) {
                    midSfxFiredForChapter = currentChapterIndex
                    audioEngine.playSfx(ch.midSfx)
                }
                if (ch.lateSfx != null && nextProgress >= ch.lateSfxAt && lateSfxFiredForChapter != currentChapterIndex) {
                    lateSfxFiredForChapter = currentChapterIndex
                    audioEngine.playSfx(ch.lateSfx)
                }

                if (nextProgress >= 1f) {
                    if (currentChapterIndex < chapters.lastIndex) {
                        currentChapterIndex += 1
                        chapterProgress = 0f
                    } else {
                        chapterProgress = 1f
                        isPlaying = false
                    }
                } else {
                    chapterProgress = nextProgress
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isLight) Color(0xFFF6F4EE) else Color(0xFF071412))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (cleanStageMode) cleanStageMode = false
            }
            .testTag("kinetic_demo_reel_root")
    ) {
        // 1. Pure Pitch-Black Studio Canvas with Moody Directional Spotlight Glow (exact reference aesthetic!)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = globalTimeSec
            val w = size.width
            val h = size.height
            drawRect(
                color = if (isLight) Color(0xFFF6F5F0) else Color(0xFF05070B)
            )
            // Soft moody studio glow behind phone (shifts subtly with scene & beat)
            val glowX = when (currentChapterIndex) {
                1 -> w * 0.24f
                4 -> w * 0.72f
                else -> w * 0.50f
            }
            val glowCenter = Offset(
                x = glowX + w * 0.04f * sin(t * 0.8f),
                y = h * (0.48f + 0.03f * cos(t * 0.7f))
            )
            val spotlightColor = when (currentChapterIndex) {
                1, 4 -> SaffronPrimary
                else -> EmeraldVerified
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        spotlightColor.copy(alpha = (if (isLight) 0.14f else 0.24f) + beatPulse * 0.08f),
                        Color.Transparent
                    ),
                    center = glowCenter,
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = glowCenter
            )
        }

        // 2. Main Animated 120 FPS Motion-Design Stage with Snappy Match-Cut Transitions
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 74.dp, bottom = 148.dp)
        ) {
            AnimatedContent(
                targetState = currentChapterIndex,
                transitionSpec = {
                    val forward = targetState >= initialState
                    (fadeIn(tween(220)) +
                        scaleIn(initialScale = 0.90f, animationSpec = tween(280)) +
                        slideInHorizontally(tween(280)) { if (forward) it / 6 else -it / 6 }) togetherWith
                        (fadeOut(tween(160)) +
                            scaleOut(targetScale = 1.08f, animationSpec = tween(180)) +
                            slideOutHorizontally(tween(180)) { if (forward) -it / 8 else it / 8 })
                },
                label = "demoReelChapterTransition"
            ) { idx ->
                val p = if (idx == currentChapterIndex) chapterProgress else 1f
                DemoReelSceneStage(
                    chapterIndex = idx,
                    progress = p,
                    beatPulse = beatPulse,
                    reelTheme = reelTheme,
                    onExploreApp = {
                        VyaparHaptics.confirm(view)
                        onDismiss()
                    }
                )
            }
        }

        // 3. Top Story-Style Progress Bar + Theme & Clean Record Controls
        AnimatedVisibility(
            visible = !cleanStageMode,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    chapters.forEachIndexed { idx, _ ->
                        val fill = when {
                            idx < currentChapterIndex -> 1f
                            idx == currentChapterIndex -> chapterProgress.coerceIn(0f, 1f)
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(chromeInk.copy(alpha = 0.18f))
                                .clickable {
                                    VyaparHaptics.tap(view)
                                    currentChapterIndex = idx
                                    chapterProgress = 0f
                                    midSfxFiredForChapter = -1
                                    lateSfxFiredForChapter = -1
                                    isPlaying = true
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(fill)
                                    .clip(CircleShape)
                                    .background(if (idx == currentChapterIndex) SaffronPrimary else EmeraldVerified)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = chromeInk.copy(alpha = 0.10f),
                        shape = CircleShape,
                        modifier = Modifier.border(1.dp, activeChapter.accent.copy(alpha = 0.55f), CircleShape)
                    ) {
                        Text(
                            text = activeChapter.tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLight && activeChapter.accent == SaffronBright) SaffronPrimary else activeChapter.accent,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        // 1-Tap Switch between Midnight Neon & Studio Light Reel aesthetic!
                        IconButton(
                            onClick = {
                                VyaparHaptics.tap(view)
                                reelTheme = if (isLight) ReelVisualTheme.MIDNIGHT_NEON else ReelVisualTheme.STUDIO_IVORY
                            },
                            modifier = Modifier.testTag("demo_reel_theme_toggle")
                        ) {
                            Icon(
                                imageVector = if (isLight) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                                contentDescription = "Switch reel visual theme",
                                tint = SaffronPrimary
                            )
                        }

                        Surface(
                            color = chromeInk.copy(alpha = 0.10f),
                            shape = CircleShape,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    VyaparHaptics.tap(view)
                                    cleanStageMode = true
                                }
                                .testTag("demo_reel_clean_stage_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Fullscreen, contentDescription = "Clean recording mode", tint = chromeInk, modifier = Modifier.size(16.dp))
                                Text("Clean", style = MaterialTheme.typography.labelSmall, color = chromeInk, fontWeight = FontWeight.Bold)
                            }
                        }

                        IconButton(
                            onClick = {
                                VyaparHaptics.tap(view)
                                onDismiss()
                            },
                            modifier = Modifier.testTag("demo_reel_close_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Demo Reel", tint = chromeInk)
                        }
                    }
                }
            }
        }

        // 4. Bottom Kinetic Caption Pill + Cinema Controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isLight) Color(0xFF0E1B18).copy(alpha = 0.88f) else Color.Black.copy(alpha = 0.48f))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = activeChapter.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            AnimatedVisibility(
                visible = !cleanStageMode,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(chromeInk.copy(alpha = 0.10f))
                        .border(1.dp, chromeInk.copy(alpha = 0.18f), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            VyaparHaptics.tap(view)
                            bgmEnabled = !bgmEnabled
                        },
                        modifier = Modifier.testTag("demo_reel_bgm_toggle")
                    ) {
                        Icon(
                            imageVector = if (bgmEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                            contentDescription = "Toggle BGM",
                            tint = if (bgmEnabled) EmeraldVerified else chromeInk.copy(alpha = 0.45f)
                        )
                    }

                    IconButton(
                        onClick = {
                            VyaparHaptics.tap(view)
                            if (currentChapterIndex > 0) {
                                currentChapterIndex -= 1
                                chapterProgress = 0f
                                midSfxFiredForChapter = -1
                                lateSfxFiredForChapter = -1
                                isPlaying = true
                            }
                        },
                        modifier = Modifier.testTag("demo_reel_prev_button")
                    ) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous chapter", tint = chromeInk)
                    }

                    Surface(
                        color = SaffronPrimary,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                VyaparHaptics.confirm(view)
                                if (!isPlaying && currentChapterIndex == chapters.lastIndex && chapterProgress >= 0.98f) {
                                    currentChapterIndex = 0
                                    chapterProgress = 0f
                                    midSfxFiredForChapter = -1
                                    lateSfxFiredForChapter = -1
                                    isPlaying = true
                                } else {
                                    isPlaying = !isPlaying
                                }
                            }
                            .testTag("demo_reel_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when {
                                    isPlaying -> Icons.Filled.Pause
                                    currentChapterIndex == chapters.lastIndex && chapterProgress >= 0.98f -> Icons.Filled.Replay
                                    else -> Icons.Filled.PlayArrow
                                },
                                contentDescription = "Play or pause demo video",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            VyaparHaptics.tap(view)
                            if (currentChapterIndex < chapters.lastIndex) {
                                currentChapterIndex += 1
                                chapterProgress = 0f
                                midSfxFiredForChapter = -1
                                lateSfxFiredForChapter = -1
                                isPlaying = true
                            }
                        },
                        modifier = Modifier.testTag("demo_reel_next_button")
                    ) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Next chapter", tint = chromeInk)
                    }

                    IconButton(
                        onClick = {
                            VyaparHaptics.tap(view)
                            voiceoverEnabled = !voiceoverEnabled
                            if (!voiceoverEnabled) narrator.stopSpeaking()
                        },
                        modifier = Modifier.testTag("demo_reel_voiceover_toggle")
                    ) {
                        Icon(
                            imageVector = if (voiceoverEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Toggle voiceover",
                            tint = if (voiceoverEnabled) SaffronPrimary else chromeInk.copy(alpha = 0.45f)
                        )
                    }
                }
            }
        }
    }
}
