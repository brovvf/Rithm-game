package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Deep Midnight Concert Hall Surfaces
val MidnightVoid = Color(0xFF060812)
val DeepObsidian = Color(0xFF0A0F20)
val StageNavy = Color(0xFF101730)
val GlassSurface = Color(0xFF162040)
val GlassSurfaceElevated = Color(0xFF1D2A52)
val HairlineGlow = Color(0xFF2B3B6B)

// Text Hierarchy
val StarWhite = Color(0xFFF4F7FF)
val MistSilver = Color(0xFFB3C0E0)
val SlateDim = Color(0xFF7080A8)

// Lane Palette: Neon (Default)
val NeonCyan = Color(0xFF00E5FF)
val NeonCyanDeep = Color(0xFF0097B2)
val NeonViolet = Color(0xFFB388FF)
val NeonVioletDeep = Color(0xFF6D3CE8)
val NeonMagenta = Color(0xFFFF4D94)
val NeonMagentaDeep = Color(0xFFD6196A)
val NeonGold = Color(0xFFFFD54F)
val NeonGoldDeep = Color(0xFFFF9800)

// Lane Palette: Crystal
val CrystalIce = Color(0xFF80F3FF)
val CrystalIceDeep = Color(0xFF18B7D1)
val CrystalMint = Color(0xFF69F0AE)
val CrystalMintDeep = Color(0xFF00B26F)
val CrystalSapphire = Color(0xFF64B5F6)
val CrystalSapphireDeep = Color(0xFF1E6DE6)
val CrystalPearl = Color(0xFFE1F5FE)
val CrystalPearlDeep = Color(0xFF6DAEDB)

// Lane Palette: Sunset
val SunsetCoral = Color(0xFFFF6E6E)
val SunsetCoralDeep = Color(0xFFD93644)
val SunsetTangerine = Color(0xFFFFA726)
val SunsetTangerineDeep = Color(0xFFE66A00)
val SunsetAmber = Color(0xFFFFEE58)
val SunsetAmberDeep = Color(0xFFD4A200)
val SunsetOrchid = Color(0xFFEA80FC)
val SunsetOrchidDeep = Color(0xFFA020F0)

// Semantic Game Status
val StatusPerfect = Color(0xFF42FFF5)
val StatusGreat = Color(0xFFB388FF)
val StatusGood = Color(0xFFFFD54F)
val StatusMiss = Color(0xFFFF5277)
val GradeSGold = Color(0xFFFFD740)
val GradeAGreen = Color(0xFF53F2B0)
val GradeBBlue = Color(0xFF4FC3F7)
val GradeCPurple = Color(0xFFB388FF)

enum class NotePalette(
    val id: String,
    val labelRu: String,
    val laneColors: List<Color>,
    val laneDeepColors: List<Color>
) {
    NEON(
        id = "neon",
        labelRu = "Неон",
        laneColors = listOf(NeonCyan, NeonViolet, NeonMagenta, NeonGold),
        laneDeepColors = listOf(NeonCyanDeep, NeonVioletDeep, NeonMagentaDeep, NeonGoldDeep)
    ),
    CRYSTAL(
        id = "crystal",
        labelRu = "Кристалл",
        laneColors = listOf(CrystalIce, CrystalMint, CrystalSapphire, CrystalPearl),
        laneDeepColors = listOf(CrystalIceDeep, CrystalMintDeep, CrystalSapphireDeep, CrystalPearlDeep)
    ),
    SUNSET(
        id = "sunset",
        labelRu = "Закат",
        laneColors = listOf(SunsetCoral, SunsetTangerine, SunsetAmber, SunsetOrchid),
        laneDeepColors = listOf(SunsetCoralDeep, SunsetTangerineDeep, SunsetAmberDeep, SunsetOrchidDeep)
    );

    companion object {
        fun fromId(id: String): NotePalette = entries.find { it.id == id } ?: NEON
    }
}
