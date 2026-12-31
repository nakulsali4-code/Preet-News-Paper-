package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Brand colors — Royal Navy & Amber Gold matching PREET NEWS PAPER identity
val RoyalNavy = Color(0xFF0F4C81)
val RoyalNavyDark = Color(0xFF0A355C)
val RoyalNavyLight = Color(0xFF1A66A8)
val AmberGold = Color(0xFFF59E0B)
val AmberSoft = Color(0xFFFEF3C7)
val EmeraldGreen = Color(0xFF15803D)
val EmeraldDark = Color(0xFF14532D)
val EmeraldSoft = Color(0xFFECFDF5)
val CrimsonRed = Color(0xFFDC2626)
val CrimsonSoft = Color(0xFFFEE2E2)
val SlateBg = Color(0xFFF1F5F9)
val SlateCard = Color(0xFFFFFFFF)
val SlateBorder = Color(0xFFCBD5E1)
val SlateText = Color(0xFF0F172A)
val SlateMuted = Color(0xFF64748B)
val SkySoft = Color(0xFFF0F9FF)
val SkyBorder = Color(0xFF7DD3FC)
val VioletSoft = Color(0xFFF5F3FF)
val VioletBorder = Color(0xFFC4B5FD)
val VioletText = Color(0xFF4C1D95)
val OrangeDiff = Color(0xFFFB923C)
val OrangeDiffBorder = Color(0xFFC2410C)

// Paper Category colors (GJ = Black, S = Red)
val CatColorGJ = Color(0xFF111827)
val CatColorDB = Color(0xFF2563EB)
val CatColorS = Color(0xFFDC2626)
val CatColorTIMES = Color(0xFF7C3AED)
val CatColorET = Color(0xFFEA580C)
val CatColorMITR = Color(0xFF0D9488)

fun paperCategoryColor(category: String): Color = when (category) {
    "GJ" -> CatColorGJ
    "DB" -> CatColorDB
    "S" -> CatColorS
    "TIMES" -> CatColorTIMES
    "ET" -> CatColorET
    "MITR" -> CatColorMITR
    else -> RoyalNavy
}

// Vibrant login gradient colors matching v32
val LoginRainbowColors = listOf(
    Color(0xFFE11D48),
    Color(0xFFF97316),
    Color(0xFFEAB308),
    Color(0xFF22C55E),
    Color(0xFF06B6D4),
    Color(0xFF6366F1),
    Color(0xFFA855F7)
)

// High-contrast rich rainbow gradient for compact top header banner & rainbow buttons
val RichRainbowColors = listOf(
    Color(0xFFBE123C),
    Color(0xFFEA580C),
    Color(0xFFB45309),
    Color(0xFF047857),
    Color(0xFF0E7490),
    Color(0xFF4338CA),
    Color(0xFF7E22CE)
)

// Distinct background colors for each of the 3 staff members
val StaffSandipColor = Color(0xFF1D4ED8) // Royal Blue
val StaffPankajColor = Color(0xFF0F766E) // Deep Teal
val StaffNakulColor = Color(0xFFBE185D)  // Vibrant Berry Pink
val StaffAllColor = Color(0xFFD97706)    // Warm Amber

fun staffBgColor(staffIdOrName: String): Color {
    val key = staffIdOrName.trim().uppercase()
    return when {
        key == "STAFF01" || key.contains("SANDIP") || key.contains("સંદીપ") -> StaffSandipColor
        key == "STAFF02" || key.contains("PANKAJ") || key.contains("પંકજ") -> StaffPankajColor
        key == "STAFF03" || key.contains("NAKUL") || key.contains("નકુલ") -> StaffNakulColor
        key == "ALL" || key.contains("બધા") -> StaffAllColor
        else -> RoyalNavy
    }
}

// Line-specific colors matching each line name (Golden, Silver, Society)
val LineGoldenBadge = Color(0xFFB45309)
val LineGoldenBg = Color(0xFFFEF3C7)
val LineGoldenText = Color(0xFF78350F)

val LineSilverBadge = Color(0xFF475569)
val LineSilverBg = Color(0xFFE2E8F0)
val LineSilverText = Color(0xFF1E293B)

val LineSocietyBadge = Color(0xFF0F766E)
val LineSocietyBg = Color(0xFFCCFBF1)
val LineSocietyText = Color(0xFF115E59)

fun lineBadgeColor(lineName: String): Color {
    val key = lineName.trim().uppercase()
    return when {
        key.contains("GOLDEN") || key.contains("ગોલ્ડન") -> LineGoldenBadge
        key.contains("SILVER") || key.contains("સિલ્વર") -> LineSilverBadge
        key.contains("SOCIETY") || key.contains("સોસાયટી") -> LineSocietyBadge
        else -> RoyalNavy
    }
}

fun lineBgColor(lineName: String): Color {
    val key = lineName.trim().uppercase()
    return when {
        key.contains("GOLDEN") || key.contains("ગોલ્ડન") -> LineGoldenBg
        key.contains("SILVER") || key.contains("સિલ્વર") -> LineSilverBg
        key.contains("SOCIETY") || key.contains("સોસાયટી") -> LineSocietyBg
        else -> Color.White
    }
}

fun lineTextColor(lineName: String): Color {
    val key = lineName.trim().uppercase()
    return when {
        key.contains("GOLDEN") || key.contains("ગોલ્ડન") -> LineGoldenText
        key.contains("SILVER") || key.contains("સિલ્વર") -> LineSilverText
        key.contains("SOCIETY") || key.contains("સોસાયટી") -> LineSocietyText
        else -> SlateText
    }
}



