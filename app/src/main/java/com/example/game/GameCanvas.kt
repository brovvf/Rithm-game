package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.model.Judgment
import com.example.model.Note
import com.example.model.NoteState
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.GradeSGold
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.NotePalette
import com.example.ui.theme.StarWhite
import com.example.ui.theme.StatusGood
import com.example.ui.theme.StatusGreat
import com.example.ui.theme.StatusMiss
import com.example.ui.theme.StatusPerfect
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private val KEY_HINT_LABELS = listOf("1", "2", "3", "4")

@Composable
fun GameCanvas(
    engine: GameEngine,
    frameTick: Long,
    scrollDurationMs: Long,
    palette: NotePalette,
    screenShakeEnabled: Boolean,
    keyHintsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    // Native Paint cached for crisp floating judgment text & combo watermark
    val textPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Read frameTick so Compose invalidates only this draw phase every vsync
        @Suppress("UNUSED_EXPRESSION")
        frameTick

        val w = size.width
        val h = size.height
        val laneW = w / 4f
        val hitY = h * 0.84f
        engine.hitLineYNorm = 0.84f

        // Optional subtle micro screen shake
        val shakePx = if (screenShakeEnabled && engine.shakeIntensity > 0.01f) {
            val amp = engine.shakeIntensity * 7f
            sin(engine.elapsedVisualSec * 65f) * amp
        } else {
            0f
        }

        val songMs = engine.songTimeMs
        val energy = engine.ambientEnergy
        val fever = engine.feverIntensity

        // 1. Deep concert-hall atmospheric background with live music energy glow
        drawBackgroundStage(w, h, hitY, laneW, energy, fever, palette, engine.missVignette)

        // 2. Live reactive equalizer bars behind the highway
        drawReactiveEqualizer(w, h, hitY, engine, palette)

        // 3. Fever speed lines along side edges
        if (fever > 0.05f) {
            drawFeverSpeedLines(w, h, engine, fever, palette)
        }

        // 4. Glassmorphic lanes, scrolling beat measure lines, and vertical light beams on press
        drawLanesAndBeams(w, h, hitY, laneW, shakePx, songMs, scrollDurationMs, engine, palette)

        // 5. Center translucent combo watermark (subtle background excitement!)
        drawComboWatermark(w, hitY, engine, palette, textPaint)

        // 6. Hit line horizon strip + receptor brackets
        drawHitLine(w, hitY, laneW, energy, fever, palette)

        // 7. Falling Notes & Glowing Hold Ribbons (Зажатия)
        drawNotesAndHolds(w, h, hitY, laneW, shakePx, songMs, scrollDurationMs, engine, palette)

        // 8. Expanding shockwave rings
        drawShockwaves(hitY, laneW, engine, palette)

        // 9. Bottom 3D Glass Piano Keys (depressed tactile travel!)
        drawPianoKeys(w, h, hitY, laneW, engine, palette, keyHintsEnabled, textPaint)

        // 10. Burst Sparks & Diamond Particles
        drawParticles(w, h, engine, palette)

        // 11. Floating Judgment Popups (ИДЕАЛЬНО / ОТЛИЧНО / ЗАЖАТИЕ!)
        drawFloatingJudgments(hitY, laneW, engine, textPaint)
    }
}

private fun DrawScope.drawBackgroundStage(
    w: Float,
    h: Float,
    hitY: Float,
    laneW: Float,
    energy: Float,
    fever: Float,
    palette: NotePalette,
    missVignette: Float
) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                MidnightVoid,
                DeepObsidian,
                Color(0xFF0E1632)
            )
        )
    )

    // Reactive top ambient halo driven by song energy & fever
    val primaryGlow = palette.laneColors[0].copy(alpha = 0.07f + energy * 0.14f + fever * 0.08f)
    val accentGlow = palette.laneColors[2].copy(alpha = 0.06f + energy * 0.12f + fever * 0.10f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(primaryGlow, Color.Transparent),
            center = Offset(w * 0.25f, hitY * 0.65f),
            radius = w * 0.78f
        ),
        radius = w * 0.78f,
        center = Offset(w * 0.25f, hitY * 0.65f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accentGlow, Color.Transparent),
            center = Offset(w * 0.78f, hitY * 0.42f),
            radius = w * 0.72f
        ),
        radius = w * 0.72f,
        center = Offset(w * 0.78f, hitY * 0.42f)
    )

    // Faint horizon pool behind the 4 keys
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                palette.laneColors[1].copy(alpha = 0.06f + energy * 0.10f),
                palette.laneColors[3].copy(alpha = 0.04f + fever * 0.10f)
            ),
            startY = hitY - laneW * 2.2f,
            endY = h
        ),
        topLeft = Offset(0f, hitY - laneW * 2.2f),
        size = Size(w, h - (hitY - laneW * 2.2f))
    )

    // Subtle red edge flash on miss
    if (missVignette > 0.01f) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    StatusMiss.copy(alpha = missVignette * 0.22f),
                    Color.Transparent,
                    StatusMiss.copy(alpha = missVignette * 0.26f)
                )
            )
        )
    }
}

private fun DrawScope.drawReactiveEqualizer(
    w: Float,
    h: Float,
    hitY: Float,
    engine: GameEngine,
    palette: NotePalette
) {
    val barCount = 24
    val barW = w / barCount
    val maxBarH = h * 0.22f
    val t = engine.songTimeMs
    for (i in 0 until barCount) {
        val sampleOffset = (i - barCount / 2) * 55L
        val e = engine.beatMap.energyAt(t + sampleOffset)
        val wave = 0.25f + 0.75f * kotlin.math.abs(sin(engine.elapsedVisualSec * 3.5f + i * 0.55f))
        val barH = maxBarH * (0.12f + e * 0.88f) * wave
        val color = palette.laneColors[(i * 4) / barCount]
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    color.copy(alpha = 0.06f + e * 0.10f)
                ),
                startY = hitY - barH,
                endY = hitY
            ),
            topLeft = Offset(i * barW + 2f, hitY - barH),
            size = Size(barW - 4f, barH)
        )
    }
}

private fun DrawScope.drawFeverSpeedLines(
    w: Float,
    h: Float,
    engine: GameEngine,
    fever: Float,
    palette: NotePalette
) {
    val lineColor = if (fever > 0.85f) GradeSGold else palette.laneColors[0]
    for (line in engine.speedLines) {
        val x = line.x * w
        val y = line.y * h
        val len = line.length * h
        drawLine(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    lineColor.copy(alpha = line.alpha * fever * 0.55f),
                    Color.Transparent
                ),
                startY = y,
                endY = y + len
            ),
            start = Offset(x, y),
            end = Offset(x, y + len),
            strokeWidth = 2.5f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawLanesAndBeams(
    w: Float,
    h: Float,
    hitY: Float,
    laneW: Float,
    shakePx: Float,
    songMs: Long,
    scrollDurationMs: Long,
    engine: GameEngine,
    palette: NotePalette
) {
    // Lane dividers
    for (i in 1..3) {
        val x = i * laneW + shakePx
        drawLine(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.03f),
                    Color.White.copy(alpha = 0.15f),
                    Color.White.copy(alpha = 0.25f)
                ),
                startY = 0f,
                endY = hitY
            ),
            start = Offset(x, 0f),
            end = Offset(x, h),
            strokeWidth = 1.5f
        )
    }

    // Beat measure horizontal bars scrolling smoothly with the song's detected BPM!
    val pxPerMs = hitY / scrollDurationMs.toFloat()
    val beats = engine.beatMap.beatTimesMs
    for (bTime in beats) {
        val dt = bTime - songMs
        if (dt < -120L) continue
        if (dt > scrollDurationMs) break
        val y = hitY - dt * pxPerMs
        if (y in 0f..hitY) {
            val alpha = (y / hitY).coerceIn(0f, 1f) * 0.14f
            drawLine(
                color = StarWhite.copy(alpha = alpha),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.2f
            )
        }
    }

    // Luminous vertical laser light beams rising when keys are pressed or flashing!
    for (lane in 0..3) {
        val flash = engine.lanePressFlash[lane]
        val pressed = engine.lanePressed[lane]
        val intensity = max(flash, if (pressed) 0.58f else 0f)
        if (intensity > 0.01f) {
            val c = palette.laneColors[lane]
            val beamH = hitY * (0.48f + intensity * 0.42f)
            val left = lane * laneW + shakePx
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        c.copy(alpha = 0.08f * intensity),
                        c.copy(alpha = 0.34f * intensity)
                    ),
                    startY = hitY - beamH,
                    endY = hitY
                ),
                topLeft = Offset(left + 2f, hitY - beamH),
                size = Size(laneW - 4f, beamH)
            )
            // Bright inner edge rays
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, c.copy(alpha = 0.55f * intensity)),
                    startY = hitY - beamH * 0.7f,
                    endY = hitY
                ),
                start = Offset(left + 3f, hitY - beamH * 0.7f),
                end = Offset(left + 3f, hitY),
                strokeWidth = 2.5f
            )
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, c.copy(alpha = 0.55f * intensity)),
                    startY = hitY - beamH * 0.7f,
                    endY = hitY
                ),
                start = Offset(left + laneW - 3f, hitY - beamH * 0.7f),
                end = Offset(left + laneW - 3f, hitY),
                strokeWidth = 2.5f
            )
        }
    }
}

private fun DrawScope.drawComboWatermark(
    w: Float,
    hitY: Float,
    engine: GameEngine,
    palette: NotePalette,
    textPaint: Paint
) {
    val combo = engine.stats.combo
    if (combo < 3) return
    val scale = 1f + engine.comboBounce * 0.16f
    val color = when (engine.stats.multiplier) {
        4 -> GradeSGold
        3 -> palette.laneColors[2]
        2 -> palette.laneColors[0]
        else -> StarWhite
    }
    val nc = drawContext.canvas.nativeCanvas
    textPaint.textSize = (w * 0.22f) * scale
    textPaint.color = color.copy(alpha = 0.16f + engine.comboBounce * 0.14f).toArgb()
    nc.drawText(combo.toString(), w * 0.5f, hitY * 0.44f, textPaint)

    textPaint.textSize = w * 0.038f
    textPaint.color = color.copy(alpha = 0.30f + engine.comboBounce * 0.20f).toArgb()
    nc.drawText("КОМБО", w * 0.5f, hitY * 0.44f + w * 0.055f, textPaint)
}

private fun DrawScope.drawHitLine(
    w: Float,
    hitY: Float,
    laneW: Float,
    energy: Float,
    fever: Float,
    palette: NotePalette
) {
    // Glowing outer aura behind hit line
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                StarWhite.copy(alpha = 0.12f + energy * 0.14f),
                Color.Transparent
            ),
            startY = hitY - 22f,
            endY = hitY + 22f
        ),
        topLeft = Offset(0f, hitY - 22f),
        size = Size(w, 44f)
    )

    // Colored neon segment per lane along the hit horizon
    for (lane in 0..3) {
        val left = lane * laneW
        val c = palette.laneColors[lane]
        drawLine(
            color = c.copy(alpha = 0.65f + fever * 0.30f),
            start = Offset(left + 4f, hitY),
            end = Offset(left + laneW - 4f, hitY),
            strokeWidth = 5f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = StarWhite.copy(alpha = 0.85f),
            start = Offset(left + 12f, hitY),
            end = Offset(left + laneW - 12f, hitY),
            strokeWidth = 1.8f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawNotesAndHolds(
    w: Float,
    h: Float,
    hitY: Float,
    laneW: Float,
    shakePx: Float,
    songMs: Long,
    scrollDurationMs: Long,
    engine: GameEngine,
    palette: NotePalette
) {
    val pxPerMs = hitY / scrollDurationMs.toFloat()
    val tileHeight = (h * 0.052f).coerceIn(40f, 76f)
    val horizontalPad = laneW * 0.075f
    val corner = CornerRadius(tileHeight * 0.24f, tileHeight * 0.24f)

    for (note in engine.notes) {
        if (note.state == NoteState.HIT || note.state == NoteState.MISSED || note.state == NoteState.HOLD_BROKEN) {
            continue
        }
        val startDt = note.timeMs - songMs
        val endDt = note.endTimeMs - songMs

        // Cull off-screen notes
        if (startDt > scrollDurationMs + 120L) continue
        if (endDt < -260L) continue

        val headY = if (note.state == NoteState.HOLDING) {
            hitY
        } else {
            hitY - startDt * pxPerMs
        }
        val tailY = hitY - endDt * pxPerMs

        val laneColor = palette.laneColors[note.lane]
        val laneDeep = palette.laneDeepColors[note.lane]
        val left = note.lane * laneW + horizontalPad + shakePx
        val tileW = laneW - horizontalPad * 2f

        if (note.isHold) {
            drawHoldRibbon(
                note = note,
                left = left,
                tileW = tileW,
                headY = headY,
                tailY = tailY,
                tileHeight = tileHeight,
                laneColor = laneColor,
                laneDeep = laneDeep,
                visualSec = engine.elapsedVisualSec
            )
        } else {
            drawTapTile(
                left = left,
                tileW = tileW,
                centerY = headY,
                tileHeight = tileHeight,
                corner = corner,
                laneColor = laneColor,
                laneDeep = laneDeep,
                strength = note.strength
            )
        }
    }
}

private fun DrawScope.drawHoldRibbon(
    note: Note,
    left: Float,
    tileW: Float,
    headY: Float,
    tailY: Float,
    tileHeight: Float,
    laneColor: Color,
    laneDeep: Color,
    visualSec: Float
) {
    val isHolding = note.state == NoteState.HOLDING
    val beamTop = tailY.coerceAtLeast(-20f)
    val beamBottom = headY
    val beamH = (beamBottom - beamTop).coerceAtLeast(0f)
    val bodyInset = tileW * 0.14f
    val bodyLeft = left + bodyInset
    val bodyW = tileW - bodyInset * 2f
    val pulse = 0.72f + 0.28f * sin(visualSec * (if (isHolding) 18f else 7f) + note.id)

    if (beamH > 2f) {
        // Soft outer glow halo around hold ribbon
        drawRoundRect(
            color = laneColor.copy(alpha = (if (isHolding) 0.34f else 0.18f) * pulse),
            topLeft = Offset(bodyLeft - 7f, beamTop),
            size = Size(bodyW + 14f, beamH),
            cornerRadius = CornerRadius(bodyW * 0.3f, bodyW * 0.3f)
        )

        // Luminous gradient body
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    laneColor.copy(alpha = if (isHolding) 0.55f else 0.38f),
                    laneDeep.copy(alpha = if (isHolding) 0.88f else 0.68f),
                    laneColor.copy(alpha = if (isHolding) 0.96f else 0.82f)
                ),
                startY = beamTop,
                endY = beamBottom
            ),
            topLeft = Offset(bodyLeft, beamTop),
            size = Size(bodyW, beamH),
            cornerRadius = CornerRadius(bodyW * 0.22f, bodyW * 0.22f)
        )

        // Inner bright center spine
        val spineW = bodyW * 0.22f
        val spineX = bodyLeft + (bodyW - spineW) / 2f
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    StarWhite.copy(alpha = 0.30f * pulse),
                    StarWhite.copy(alpha = if (isHolding) 0.92f else 0.58f)
                ),
                startY = beamTop,
                endY = beamBottom
            ),
            topLeft = Offset(spineX, beamTop + 6f),
            size = Size(spineW, (beamH - 12f).coerceAtLeast(1f)),
            cornerRadius = CornerRadius(spineW, spineW)
        )

        // Animated traveling energy chevrons along the hold ribbon
        val stepPx = 56f
        val scrollOffset = ((visualSec * (if (isHolding) 280f else 110f)) % stepPx)
        var cy = beamBottom - scrollOffset
        while (cy > beamTop + 18f) {
            val midX = bodyLeft + bodyW / 2f
            val path = Path().apply {
                moveTo(bodyLeft + 6f, cy - 8f)
                lineTo(midX, cy + 5f)
                lineTo(bodyLeft + bodyW - 6f, cy - 8f)
            }
            drawPath(
                path = path,
                color = StarWhite.copy(alpha = if (isHolding) 0.72f else 0.34f),
                style = Stroke(width = 2.6f, cap = StrokeCap.Round)
            )
            cy -= stepPx
        }

        // Dual crisp side rails
        drawLine(
            color = laneColor.copy(alpha = 0.95f),
            start = Offset(bodyLeft, beamTop + 8f),
            end = Offset(bodyLeft, beamBottom),
            strokeWidth = 3f
        )
        drawLine(
            color = laneColor.copy(alpha = 0.95f),
            start = Offset(bodyLeft + bodyW, beamTop + 8f),
            end = Offset(bodyLeft + bodyW, beamBottom),
            strokeWidth = 3f
        )
    }

    // Glowing Tail Cap Diamond
    if (tailY > -30f) {
        val tailCenter = Offset(left + tileW / 2f, tailY)
        val r = bodyW * 0.32f
        val diamond = Path().apply {
            moveTo(tailCenter.x, tailCenter.y - r)
            lineTo(tailCenter.x + r, tailCenter.y)
            lineTo(tailCenter.x, tailCenter.y + r)
            lineTo(tailCenter.x - r, tailCenter.y)
            close()
        }
        drawPath(diamond, color = laneColor)
        drawPath(diamond, color = StarWhite, style = Stroke(width = 2.4f))
    }

    // Faceted Head Tile (glows intensely while holding!)
    drawTapTile(
        left = left,
        tileW = tileW,
        centerY = headY,
        tileHeight = if (isHolding) tileHeight * 1.12f else tileHeight,
        corner = CornerRadius(tileHeight * 0.25f, tileHeight * 0.25f),
        laneColor = laneColor,
        laneDeep = laneDeep,
        strength = if (isHolding) 1f else note.strength,
        isHoldHead = true
    )
}

private fun DrawScope.drawTapTile(
    left: Float,
    tileW: Float,
    centerY: Float,
    tileHeight: Float,
    corner: CornerRadius,
    laneColor: Color,
    laneDeep: Color,
    strength: Float,
    isHoldHead: Boolean = false
) {
    val top = centerY - tileHeight / 2f

    // Soft outer neon halo
    drawRoundRect(
        color = laneColor.copy(alpha = 0.24f + strength * 0.14f),
        topLeft = Offset(left - 5f, top - 5f),
        size = Size(tileW + 10f, tileHeight + 10f),
        cornerRadius = CornerRadius(corner.x + 4f, corner.y + 4f)
    )

    // Main glossy tile body
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                StarWhite.copy(alpha = 0.92f),
                laneColor,
                laneDeep
            ),
            startY = top,
            endY = top + tileHeight
        ),
        topLeft = Offset(left, top),
        size = Size(tileW, tileHeight),
        cornerRadius = corner
    )

    // Dark translucent center glass inlay for luxury piano-tile depth
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.45f),
                laneDeep.copy(alpha = 0.55f)
            ),
            startY = top + tileHeight * 0.18f,
            endY = top + tileHeight * 0.85f
        ),
        topLeft = Offset(left + tileW * 0.08f, top + tileHeight * 0.18f),
        size = Size(tileW * 0.84f, tileHeight * 0.64f),
        cornerRadius = CornerRadius(corner.x * 0.6f, corner.y * 0.6f)
    )

    // Specular edge outline
    drawRoundRect(
        color = StarWhite.copy(alpha = 0.86f),
        topLeft = Offset(left + 1f, top + 1f),
        size = Size(tileW - 2f, tileHeight - 2f),
        cornerRadius = corner,
        style = Stroke(width = 2.0f)
    )

    // Center diamond glyph on hold-note heads so player instantly distinguishes hold vs tap!
    if (isHoldHead) {
        val cx = left + tileW / 2f
        val r = tileHeight * 0.22f
        val p = Path().apply {
            moveTo(cx, centerY - r)
            lineTo(cx + r * 1.4f, centerY)
            lineTo(cx, centerY + r)
            lineTo(cx - r * 1.4f, centerY)
            close()
        }
        drawPath(p, color = StarWhite)
    }
}

private fun DrawScope.drawShockwaves(
    hitY: Float,
    laneW: Float,
    engine: GameEngine,
    palette: NotePalette
) {
    for (sw in engine.shockwaves) {
        val t = sw.progress
        val alpha = (1f - t) * (1f - t)
        val cx = (sw.lane + 0.5f) * laneW
        val baseColor = when {
            sw.isHoldBurst -> GradeSGold
            sw.isPerfect -> palette.laneColors[sw.lane]
            else -> StarWhite
        }
        val radius = laneW * (0.28f + t * (if (sw.isHoldBurst) 1.05f else 0.78f))
        drawCircle(
            color = baseColor.copy(alpha = alpha * 0.9f),
            radius = radius,
            center = Offset(cx, hitY),
            style = Stroke(width = (1f - t) * (if (sw.isHoldBurst) 9f else 6f))
        )
        if (sw.isPerfect) {
            drawCircle(
                color = StarWhite.copy(alpha = alpha * 0.65f),
                radius = radius * 0.65f,
                center = Offset(cx, hitY),
                style = Stroke(width = (1f - t) * 3.5f)
            )
        }
    }
}

private fun DrawScope.drawPianoKeys(
    w: Float,
    h: Float,
    hitY: Float,
    laneW: Float,
    engine: GameEngine,
    palette: NotePalette,
    keyHintsEnabled: Boolean,
    textPaint: Paint
) {
    val keyTopBase = hitY + 4f
    val keyH = (h - keyTopBase).coerceAtLeast(60f)
    val nc = drawContext.canvas.nativeCanvas

    // Base dock backdrop
    drawRect(
        color = Color(0xFF050711),
        topLeft = Offset(0f, hitY),
        size = Size(w, h - hitY)
    )

    for (lane in 0..3) {
        val depth = engine.laneKeyDepth[lane]
        val flash = engine.lanePressFlash[lane]
        val laneColor = palette.laneColors[lane]
        val laneDeep = palette.laneDeepColors[lane]
        val left = lane * laneW + 3f
        val kw = laneW - 6f
        val travelY = depth * 12f
        val top = keyTopBase + travelY
        val actualH = (keyH - travelY).coerceAtLeast(30f)

        // Tactile 3D glass piano key surface
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = if (depth > 0.1f || flash > 0.1f) {
                    val glowAlpha = max(depth * 0.55f, flash * 0.45f)
                    listOf(
                        laneColor.copy(alpha = glowAlpha + 0.18f),
                        laneDeep.copy(alpha = glowAlpha + 0.08f),
                        Color(0xFF0A0F20)
                    )
                } else {
                    listOf(
                        Color(0xFF1A2444),
                        Color(0xFF10162E),
                        Color(0xFF080B18)
                    )
                },
                startY = top,
                endY = top + actualH
            ),
            topLeft = Offset(left, top),
            size = Size(kw, actualH),
            cornerRadius = CornerRadius(14f, 14f)
        )

        // Luminous accent bar at the top lip of each key
        drawRoundRect(
            color = laneColor.copy(alpha = 0.48f + max(depth, flash) * 0.52f),
            topLeft = Offset(left + 8f, top + 6f),
            size = Size(kw - 16f, 8f),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Glossy key rim border
        drawRoundRect(
            color = laneColor.copy(alpha = 0.25f + max(depth, flash) * 0.65f),
            topLeft = Offset(left, top),
            size = Size(kw, actualH),
            cornerRadius = CornerRadius(14f, 14f),
            style = Stroke(width = if (depth > 0.2f) 2.8f else 1.5f)
        )

        // Subtle key number/hint label
        if (keyHintsEnabled) {
            textPaint.textSize = laneW * 0.18f
            textPaint.color = laneColor.copy(alpha = 0.35f + depth * 0.55f).toArgb()
            nc.drawText(KEY_HINT_LABELS[lane], left + kw / 2f, top + actualH * 0.42f, textPaint)
        }
    }
}

private fun DrawScope.drawParticles(
    w: Float,
    h: Float,
    engine: GameEngine,
    palette: NotePalette
) {
    for (p in engine.particles) {
        val ratio = (p.life / p.maxLife).coerceIn(0f, 1f)
        val alpha = 1f - ratio * ratio
        val px = p.x * w
        val py = p.y * h
        val sz = p.size * (1f - ratio * 0.45f)
        val baseColor = if (p.isGold) GradeSGold else palette.laneColors[p.lane]
        val c = if (ratio < 0.25f) StarWhite else baseColor

        if (p.isDiamond) {
            val d = Path().apply {
                moveTo(px, py - sz * 1.4f)
                lineTo(px + sz, py)
                lineTo(px, py + sz * 1.4f)
                lineTo(px - sz, py)
                close()
            }
            drawPath(d, color = c.copy(alpha = alpha))
        } else {
            drawCircle(
                color = baseColor.copy(alpha = alpha * 0.35f),
                radius = sz * 2.1f,
                center = Offset(px, py)
            )
            drawCircle(
                color = c.copy(alpha = alpha),
                radius = sz,
                center = Offset(px, py)
            )
        }
    }
}

private fun DrawScope.drawFloatingJudgments(
    hitY: Float,
    laneW: Float,
    engine: GameEngine,
    textPaint: Paint
) {
    val nc = drawContext.canvas.nativeCanvas
    for (j in engine.judgments) {
        val t = (j.age / j.maxAge).coerceIn(0f, 1f)
        val alpha = if (t < 0.65f) 1f else (1f - (t - 0.65f) / 0.35f)
        // Quick pop-in scale
        val pop = if (t < 0.14f) 0.72f + (t / 0.14f) * 0.46f else 1.18f - min(0.22f, (t - 0.14f) * 0.8f)
        val cx = ((j.lane + 0.5f) * laneW).coerceIn(laneW * 0.65f, laneW * 3.35f)
        val cy = hitY - laneW * 0.65f - t * 92f

        val color = when (j.judgment) {
            Judgment.PERFECT -> StatusPerfect
            Judgment.HOLD_COMPLETE -> GradeSGold
            Judgment.GREAT -> StatusGreat
            Judgment.GOOD -> StatusGood
            Judgment.MISS -> StatusMiss
        }

        textPaint.textSize = (laneW * 0.20f) * pop
        // Soft shadow for readability over glowing notes
        textPaint.setShadowLayer(10f, 0f, 2f, Color.Black.copy(alpha = alpha * 0.8f).toArgb())
        textPaint.color = color.copy(alpha = alpha).toArgb()
        nc.drawText(j.text, cx, cy, textPaint)
        textPaint.clearShadowLayer()
    }
}
