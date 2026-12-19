package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.GameResult
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GradeSGold
import com.example.ui.theme.HairlineGlow
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.MistSilver
import com.example.ui.theme.NotePalette
import com.example.ui.theme.SlateDim
import com.example.ui.theme.StarWhite
import com.example.ui.theme.StatusGood
import com.example.ui.theme.StatusGreat
import com.example.ui.theme.StatusMiss
import com.example.ui.theme.StatusPerfect
import java.util.Locale

@Composable
fun ResultsScreen(
    result: GameResult.Finished,
    palette: NotePalette,
    onReplay: () -> Unit,
    onHome: () -> Unit,
    onPickAnotherMp3: () -> Unit
) {
    BackHandler { onHome() }

    val stats = result.stats
    val grade = stats.grade
    val gColor = gradeColor(grade.symbol)

    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }
    val badgeScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.45f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "gradeScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        gColor.copy(alpha = 0.14f),
                        DeepObsidian,
                        MidnightVoid
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = stringResource(R.string.results_title),
                style = MaterialTheme.typography.headlineMedium,
                color = StarWhite
            )

            // Song badge
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = result.song.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.laneColors[0],
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${result.difficulty.labelRu} • ${result.song.bpm} BPM • Ноты: ${result.totalNotes} (зажатий: ${result.totalHolds})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MistSilver,
                    textAlign = TextAlign.Center
                )
            }

            // Big Luminous Grade Circle
            Box(
                modifier = Modifier
                    .scale(badgeScale)
                    .size(144.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                gColor.copy(alpha = 0.34f),
                                GlassSurface.copy(alpha = 0.85f)
                            )
                        )
                    )
                    .border(
                        width = 3.dp,
                        color = gColor,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = grade.symbol,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 68.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = gColor
                    )
                    Text(
                        text = grade.titleRu,
                        style = MaterialTheme.typography.labelMedium,
                        color = StarWhite
                    )
                }
            }

            if (result.isNewRecord) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(GradeSGold.copy(alpha = 0.2f))
                        .border(1.dp, GradeSGold.copy(alpha = 0.7f), RoundedCornerShape(50))
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = GradeSGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.results_new_record),
                        style = MaterialTheme.typography.labelLarge,
                        color = GradeSGold
                    )
                }
            }

            // Main Metrics Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ResultMetricCard(
                    label = stringResource(R.string.stat_score),
                    value = formatScore(stats.score),
                    accent = palette.laneColors[0],
                    modifier = Modifier.weight(1.25f)
                )
                ResultMetricCard(
                    label = stringResource(R.string.stat_max_combo),
                    value = stats.maxCombo.toString(),
                    accent = palette.laneColors[1],
                    modifier = Modifier.weight(0.95f)
                )
                ResultMetricCard(
                    label = stringResource(R.string.stat_accuracy),
                    value = String.format(Locale.getDefault(), "%.1f%%", stats.accuracy),
                    accent = gColor,
                    modifier = Modifier.weight(1.05f)
                )
            }

            // Detailed Judgment Breakdown
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = GlassSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, HairlineGlow.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BreakdownRow("Идеально", stats.perfectCount, StatusPerfect)
                    BreakdownRow("Отлично", stats.greatCount, StatusGreat)
                    BreakdownRow("Хорошо", stats.goodCount, StatusGood)
                    BreakdownRow("Зажатий удержано", stats.holdsCompleted, GradeSGold)
                    BreakdownRow("Мимо", stats.missCount, StatusMiss)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Primary Action Buttons
            Button(
                onClick = onReplay,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.laneColors[0],
                    contentColor = MidnightVoid
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("replay_button")
            ) {
                Icon(Icons.Rounded.Replay, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.restart),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onHome,
                    border = BorderStroke(1.dp, HairlineGlow),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("results_home_button")
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, tint = StarWhite, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.back_to_songs), color = StarWhite)
                }

                OutlinedButton(
                    onClick = onPickAnotherMp3,
                    border = BorderStroke(1.dp, palette.laneColors[2].copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("results_pick_mp3_button")
                ) {
                    Icon(
                        Icons.Rounded.AudioFile,
                        contentDescription = null,
                        tint = palette.laneColors[2],
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Другой MP3", color = palette.laneColors[2], maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ResultMetricCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = GlassSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = StarWhite,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SlateDim,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BreakdownRow(label: String, count: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MistSilver
            )
        }
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = StarWhite
        )
    }
}
