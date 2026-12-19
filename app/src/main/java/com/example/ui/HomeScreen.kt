package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Difficulty
import com.example.model.PlayableSong
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.GradeAGreen
import com.example.ui.theme.GradeBBlue
import com.example.ui.theme.GradeCPurple
import com.example.ui.theme.GradeSGold
import com.example.ui.theme.HairlineGlow
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.MistSilver
import com.example.ui.theme.NotePalette
import com.example.ui.theme.SlateDim
import com.example.ui.theme.StarWhite
import java.util.Locale

@Composable
fun HomeScreen(
    songs: List<PlayableSong>,
    selectedDifficulty: Difficulty,
    palette: NotePalette,
    onSelectDifficulty: (Difficulty) -> Unit,
    onPickMp3: () -> Unit,
    onPlaySong: (PlayableSong) -> Unit,
    onDeleteSong: (PlayableSong) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val userSongs = songs.filter { !it.isDemo }
    val demoSongs = songs.filter { it.isDemo }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MidnightVoid, DeepObsidian, Color(0xFF0A1228))
                )
            )
    ) {
        // Subtle ambient top artwork
        Image(
            painter = painterResource(id = R.drawable.img_hero_keys_1797710322680),
            contentDescription = stringResource(R.string.cd_hero_art),
            contentScale = ContentScale.Crop,
            alpha = 0.55f,
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .align(Alignment.TopCenter)
        )

        // Smooth fade into deep stage background
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MidnightVoid.copy(alpha = 0.35f),
                            MidnightVoid.copy(alpha = 0.55f),
                            DeepObsidian
                        )
                    )
                )
                .align(Alignment.TopCenter)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineLarge,
                            color = StarWhite
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            palette.laneColors.forEach { dotColor ->
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            }
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = stringResource(R.string.tagline),
                                style = MaterialTheme.typography.labelMedium,
                                color = MistSilver
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = GlassSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, HairlineGlow.copy(alpha = 0.7f))
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.cd_settings),
                                tint = StarWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Hero MP3 Picker Card
            item {
                Spacer(modifier = Modifier.height(6.dp))
                PickMp3HeroCard(
                    palette = palette,
                    onClick = onPickMp3
                )
            }

            // Difficulty Selector Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.difficulty_label).uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateDim,
                        letterSpacing = 1.4.sp
                    )
                    DifficultySelector(
                        selected = selectedDifficulty,
                        palette = palette,
                        onSelect = onSelectDifficulty
                    )
                }
            }

            // User MP3 Library Section
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = palette.laneColors[0],
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.library_header),
                        style = MaterialTheme.typography.titleLarge,
                        color = StarWhite
                    )
                    if (userSongs.isNotEmpty()) {
                        Text(
                            text = "${userSongs.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.laneColors[0],
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.laneColors[0].copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (userSongs.isEmpty()) {
                item {
                    EmptyLibraryCard(palette = palette, onPickMp3 = onPickMp3)
                }
            } else {
                items(items = userSongs, key = { it.id }) { song ->
                    SongRowCard(
                        song = song,
                        difficulty = selectedDifficulty,
                        palette = palette,
                        onPlay = { onPlaySong(song) },
                        onDelete = { onDeleteSong(song) }
                    )
                }
            }

            // Built-in Demo Piano Songs
            if (demoSongs.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Piano,
                            contentDescription = null,
                            tint = palette.laneColors[1],
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.demo_header),
                            style = MaterialTheme.typography.titleLarge,
                            color = StarWhite
                        )
                    }
                }

                items(items = demoSongs, key = { it.id }) { song ->
                    SongRowCard(
                        song = song,
                        difficulty = selectedDifficulty,
                        palette = palette,
                        onPlay = { onPlaySong(song) },
                        onDelete = null
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PickMp3HeroCard(
    palette: NotePalette,
    onClick: () -> Unit
) {
    val accentA = palette.laneColors[0]
    val accentB = palette.laneColors[2]
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accentA.copy(alpha = 0.28f),
                        GlassSurfaceElevated.copy(alpha = 0.94f),
                        accentB.copy(alpha = 0.24f)
                    )
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        accentA.copy(alpha = 0.85f),
                        palette.laneColors[1].copy(alpha = 0.55f),
                        accentB.copy(alpha = 0.75f)
                    )
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .clickable(onClick = onClick)
            .testTag("pick_mp3_button")
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(accentA, palette.laneDeepColors[1])
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AudioFile,
                    contentDescription = null,
                    tint = MidnightVoid,
                    modifier = Modifier.size(30.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.pick_mp3_cta),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = StarWhite
                )
                Text(
                    text = stringResource(R.string.pick_mp3_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistSilver
                )
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(StarWhite.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = StarWhite,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun DifficultySelector(
    selected: Difficulty,
    palette: NotePalette,
    onSelect: (Difficulty) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(GlassSurface.copy(alpha = 0.85f))
            .border(1.dp, HairlineGlow.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Difficulty.entries.forEachIndexed { idx, diff ->
            val isSelected = diff == selected
            val accent = palette.laneColors[idx.coerceAtMost(2)]
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) accent.copy(alpha = 0.22f) else Color.Transparent,
                label = "diffBg"
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) accent.copy(alpha = 0.78f) else Color.Transparent,
                label = "diffBorder"
            )
            val scale by animateFloatAsState(
                targetValue = if (isSelected) 1f else 0.96f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "diffScale"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .scale(scale)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                    .clickable { onSelect(diff) }
                    .testTag("difficulty_${diff.id}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = diff.labelRu,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) StarWhite else MistSilver
                )
            }
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    palette: NotePalette,
    onPickMp3: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onPickMp3),
        shape = RoundedCornerShape(20.dp),
        color = GlassSurface.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, HairlineGlow.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(palette.laneColors[0].copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = palette.laneColors[0],
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.empty_library_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = StarWhite
                )
                Text(
                    text = stringResource(R.string.empty_library_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateDim
                )
            }
        }
    }
}

@Composable
private fun SongRowCard(
    song: PlayableSong,
    difficulty: Difficulty,
    palette: NotePalette,
    onPlay: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val accentIndex = (song.id.toInt().and(Int.MAX_VALUE)) % 4
    val accent = palette.laneColors[accentIndex]
    val bestScore = song.bestScoreFor(difficulty)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onPlay)
            .testTag("song_card_${song.id}"),
        shape = RoundedCornerShape(20.dp),
        color = GlassSurface.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, HairlineGlow.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = if (onDelete != null) 4.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Luminous Icon / Grade Badge
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.28f),
                                palette.laneDeepColors[accentIndex].copy(alpha = 0.14f)
                            )
                        )
                    )
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (song.bestGrade.isNotBlank() && bestScore > 0L) {
                    Text(
                        text = song.bestGrade,
                        style = MaterialTheme.typography.headlineMedium,
                        color = gradeColor(song.bestGrade)
                    )
                } else {
                    Icon(
                        imageVector = if (song.isDemo) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = StarWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (song.durationMs > 0L) {
                        Text(
                            text = formatDuration(song.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MistSilver
                        )
                    }
                    if (song.bpm > 0) {
                        Text(
                            text = "${song.bpm} BPM",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                }
                if (bestScore > 0L) {
                    Text(
                        text = "Рекорд (${difficulty.labelRu}): ${formatScore(bestScore)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GradeSGold
                    )
                }
            }

            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_song_${song.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete),
                        tint = SlateDim,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_song),
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

fun gradeColor(grade: String): Color = when (grade) {
    "S" -> GradeSGold
    "A" -> GradeAGreen
    "B" -> GradeBBlue
    "C" -> GradeCPurple
    else -> MistSilver
}

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.getDefault(), "%d:%02d", min, sec)
}

fun formatScore(score: Long): String = String.format(Locale.getDefault(), "%,d", score).replace(',', ' ')
