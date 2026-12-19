package com.example.ui

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.audio.HitSoundPlayer
import com.example.game.EngineCallbacks
import com.example.game.GameCanvas
import com.example.game.GameEngine
import com.example.model.BeatMap
import com.example.model.Difficulty
import com.example.model.GameSettings
import com.example.model.GameStats
import com.example.model.Judgment
import com.example.model.PlayableSong
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.GradeSGold
import com.example.ui.theme.HairlineGlow
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.MistSilver
import com.example.ui.theme.NotePalette
import com.example.ui.theme.SlateDim
import com.example.ui.theme.StarWhite
import com.example.ui.theme.StatusMiss
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun AnalyzingScreen(
    song: PlayableSong,
    difficulty: Difficulty,
    progress: Float,
    palette: NotePalette,
    onCancel: () -> Unit
) {
    BackHandler { onCancel() }

    val infiniteTransition = rememberInfiniteTransition(label = "analyzingBars")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MidnightVoid, DeepObsidian, Color(0xFF0E1733))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Animated 4-key luminous piano wave
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.height(76.dp)
            ) {
                for (i in 0..3) {
                    val hFrac = 0.35f + 0.65f * abs(sin(phase + i * 0.85f))
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .fillMaxHeight(hFrac)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        StarWhite,
                                        palette.laneColors[i],
                                        palette.laneDeepColors[i]
                                    )
                                )
                            )
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.analyzing_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = StarWhite
                )
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.laneColors[0],
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${difficulty.labelRu} • ${stringResource(R.string.analyzing_subtitle)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistSilver,
                    textAlign = TextAlign.Center
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0.05f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = palette.laneColors[0],
                    trackColor = GlassSurface
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MistSilver
                )
            }

            OutlinedButton(
                onClick = onCancel,
                border = BorderStroke(1.dp, HairlineGlow),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("cancel_analysis_button")
            ) {
                Text(stringResource(R.string.back_to_songs), color = MistSilver)
            }
        }
    }
}

@Composable
fun GameScreen(
    song: PlayableSong,
    audioUri: Uri,
    beatMap: BeatMap,
    difficulty: Difficulty,
    sessionId: Long,
    settings: GameSettings,
    onFinished: (GameStats) -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val currentSettings by rememberUpdatedState(settings)
    val currentOnFinished by rememberUpdatedState(onFinished)

    var uiStats by remember(sessionId) { mutableStateOf(GameStats()) }
    var frameTick by remember(sessionId) { mutableLongStateOf(0L) }
    var isPaused by remember(sessionId) { mutableStateOf(false) }
    var countdown by remember(sessionId) { mutableIntStateOf(3) }
    var isAudioStarted by remember(sessionId) { mutableStateOf(false) }
    var songProgress by remember(sessionId) { mutableFloatStateOf(0f) }

    val hitSoundPlayer = remember { HitSoundPlayer(context) }
    DisposableEffect(Unit) {
        onDispose { hitSoundPlayer.release() }
    }

    val engine = remember(sessionId) {
        GameEngine(
            beatMap = beatMap,
            difficulty = difficulty,
            callbacks = EngineCallbacks(
                onHitFeedback = { lane, judgment, isHoldTail ->
                    if (currentSettings.hapticsEnabled && judgment != Judgment.MISS) {
                        val hConst = if (isHoldTail || judgment == Judgment.PERFECT) {
                            HapticFeedbackConstants.CLOCK_TICK
                        } else {
                            HapticFeedbackConstants.VIRTUAL_KEY
                        }
                        view.performHapticFeedback(hConst)
                    }
                    if (currentSettings.hitSoundEnabled && judgment != Judgment.MISS) {
                        hitSoundPlayer.playLane(lane, volume = if (isHoldTail) 0.34f else 0.22f)
                    }
                },
                onStatsChanged = { newStats ->
                    uiStats = newStats
                },
                onSongFinished = { finalStats ->
                    currentOnFinished(finalStats)
                }
            )
        )
    }

    // Prepare MediaPlayer safely for this song session
    val mediaPlayer = remember(sessionId, audioUri) {
        try {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .build()
                )
                setDataSource(context, audioUri)
                prepare()
                setOnCompletionListener {
                    engine.finishEarlyIfAudioEnded()
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    LaunchedEffect(mediaPlayer) {
        if (mediaPlayer == null) {
            onExit()
        }
    }

    DisposableEffect(mediaPlayer) {
        onDispose {
            try {
                if (mediaPlayer?.isPlaying == true) mediaPlayer.stop()
                mediaPlayer?.release()
            } catch (_: Exception) {
            }
        }
    }

    // Auto-pause if app goes to background
    DisposableEffect(lifecycleOwner, mediaPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && isAudioStarted && !isPaused) {
                isPaused = true
                engine.releaseAllPointers()
                try {
                    if (mediaPlayer?.isPlaying == true) mediaPlayer.pause()
                } catch (_: Exception) {
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler {
        if (isPaused) {
            isPaused = false
        } else {
            isPaused = true
            engine.releaseAllPointers()
            try {
                if (mediaPlayer?.isPlaying == true) mediaPlayer.pause()
            } catch (_: Exception) {
            }
        }
    }

    // Countdown 3..2..1 before starting MP3 so notes enter smoothly from the top
    LaunchedEffect(sessionId, mediaPlayer) {
        if (mediaPlayer == null) return@LaunchedEffect
        countdown = 3
        while (countdown > 0) {
            delay(550L)
            if (!isPaused) {
                countdown--
            }
        }
        if (!isPaused) {
            try {
                mediaPlayer.start()
                isAudioStarted = true
            } catch (_: Exception) {
                isAudioStarted = true
            }
        }
    }

    // Resume / Pause sync with MediaPlayer
    LaunchedEffect(isPaused, isAudioStarted, mediaPlayer) {
        if (isAudioStarted && mediaPlayer != null) {
            try {
                if (isPaused && mediaPlayer.isPlaying) {
                    mediaPlayer.pause()
                } else if (!isPaused && !mediaPlayer.isPlaying && !engine.isFinished) {
                    mediaPlayer.start()
                }
            } catch (_: Exception) {
            }
        }
    }

    // Smooth vsync-locked frame loop fusing MediaPlayer position + monotonic clock PLL
    LaunchedEffect(sessionId, isPaused, isAudioStarted, mediaPlayer) {
        if (isPaused || !isAudioStarted || mediaPlayer == null) return@LaunchedEffect
        var lastFrameNanos = 0L
        var smoothedSongMs = try {
            mediaPlayer.currentPosition.toDouble()
        } catch (_: Exception) {
            0.0
        }

        while (!engine.isFinished) {
            withFrameNanos { nowNanos ->
                val dtSec = if (lastFrameNanos == 0L) {
                    1f / 60f
                } else {
                    ((nowNanos - lastFrameNanos) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
                }
                lastFrameNanos = nowNanos

                val rawAudioMs = try {
                    mediaPlayer.currentPosition.toDouble()
                } catch (_: Exception) {
                    smoothedSongMs + dtSec * 1000.0
                }
                // Advance smoothly by frame dt, gently correcting drift toward MediaPlayer
                smoothedSongMs += dtSec * 1000.0
                val drift = rawAudioMs - smoothedSongMs
                smoothedSongMs += if (abs(drift) > 90.0) drift else drift * 0.18

                val adjustedMs = (smoothedSongMs - currentSettings.audioOffsetMs).toLong().coerceAtLeast(0L)
                engine.update(adjustedMs, dtSec)

                if (beatMap.durationMs > 0L) {
                    songProgress = (adjustedMs.toFloat() / beatMap.durationMs).coerceIn(0f, 1f)
                }
                frameTick++
            }
        }
    }

    val scrollDurationMs = (difficulty.baseScrollMs / settings.speedMultiplier).toLong().coerceIn(520L, 2100L)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightVoid)
            .pointerInput(sessionId, isPaused) {
                if (isPaused) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        for (change in event.changes) {
                            val lane = ((change.position.x / w) * 4f).toInt().coerceIn(0, 3)
                            val pid = change.id.value
                            val songMs = engine.songTimeMs
                            when {
                                change.pressed && !change.previousPressed -> {
                                    engine.onPointerDown(pid, lane, songMs)
                                }
                                !change.pressed && change.previousPressed -> {
                                    engine.onPointerUp(pid, songMs)
                                }
                                change.pressed -> {
                                    engine.onPointerMove(pid, lane)
                                }
                            }
                            change.consume()
                        }
                    }
                }
            }
    ) {
        // Real-time 4-key vertical piano canvas
        GameCanvas(
            engine = engine,
            frameTick = frameTick,
            scrollDurationMs = scrollDurationMs,
            palette = settings.palette,
            screenShakeEnabled = settings.screenShakeEnabled,
            keyHintsEnabled = settings.keyHintsEnabled
        )

        // Minimal translucent top HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Song Progress Thin Glowing Bar
            LinearProgressIndicator(
                progress = { songProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = settings.palette.laneColors[0],
                trackColor = StarWhite.copy(alpha = 0.14f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = DeepObsidian.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, StarWhite.copy(alpha = 0.18f))
                ) {
                    IconButton(
                        onClick = {
                            isPaused = true
                            engine.releaseAllPointers()
                        },
                        modifier = Modifier.testTag("pause_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = stringResource(R.string.cd_pause),
                            tint = StarWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Live Score & Accuracy Center Cluster
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatScore(uiStats.score),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = StarWhite
                    )
                    Text(
                        text = String.format(Locale.getDefault(), "%.1f%% • %s", uiStats.accuracy, song.title),
                        style = MaterialTheme.typography.labelSmall,
                        color = MistSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 220.dp)
                    )
                }

                // Multiplier Badge
                val multColor = when (uiStats.multiplier) {
                    4 -> GradeSGold
                    3 -> settings.palette.laneColors[2]
                    2 -> settings.palette.laneColors[0]
                    else -> MistSilver
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DeepObsidian.copy(alpha = 0.72f))
                        .padding(3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "×${uiStats.multiplier}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = multColor
                    )
                }
            }
        }

        // Countdown Overlay
        AnimatedVisibility(
            visible = countdown > 0 && !isPaused,
            enter = scaleIn() + fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = countdown.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 84.sp),
                    color = settings.palette.laneColors[(countdown % 4)]
                )
                Text(
                    text = "Ноты: ${beatMap.totalNotes} • Зажатий: ${beatMap.holdNotesCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = StarWhite.copy(alpha = 0.85f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(DeepObsidian.copy(alpha = 0.7f))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        // Pause Overlay
        AnimatedVisibility(
            visible = isPaused,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MidnightVoid.copy(alpha = 0.78f))
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = GlassSurfaceElevated.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, HairlineGlow),
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.paused_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = StarWhite
                        )
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistSilver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Button(
                            onClick = { isPaused = false },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = settings.palette.laneColors[0],
                                contentColor = MidnightVoid
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("resume_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.resume),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        OutlinedButton(
                            onClick = onRestart,
                            border = BorderStroke(1.dp, HairlineGlow),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("pause_restart_button")
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = null, tint = StarWhite)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.restart),
                                color = StarWhite,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        OutlinedButton(
                            onClick = onExit,
                            border = BorderStroke(1.dp, StatusMiss.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("pause_exit_button")
                        ) {
                            Icon(Icons.Rounded.Home, contentDescription = null, tint = MistSilver)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.back_to_songs),
                                color = MistSilver,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}
