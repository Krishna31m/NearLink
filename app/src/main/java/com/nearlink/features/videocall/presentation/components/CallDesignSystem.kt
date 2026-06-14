package com.nearlink.features.videocall.presentation.components

import androidx.compose.ui.graphics.Color

// ─────────────────────────────────────────────────────────────────────────────
// NearLink Video Call — Design Tokens
// ─────────────────────────────────────────────────────────────────────────────
object CallColors {
    // Base
    val Black         = Color(0xFF000000)
    val DeepBlack     = Color(0xFF0A0A0F)
    val Surface       = Color(0xFF12121A)
    val SurfaceElevated = Color(0xFF1C1C28)

    // Glass overlays
    val Glass10       = Color(0x1AFFFFFF)
    val Glass20       = Color(0x33FFFFFF)
    val Glass30       = Color(0x4DFFFFFF)
    val GlassDark     = Color(0x80000000)
    val GlassDark60   = Color(0x99000000)

    // Accents
    val ElectricBlue  = Color(0xFF4FC3F7)
    val NeonPurple    = Color(0xFFBB86FC)
    val Teal          = Color(0xFF26D7C0)
    val CoralRed      = Color(0xFFFF6B6B)
    val Amber         = Color(0xFFFFB74D)
    val GreenActive   = Color(0xFF4CAF50)

    // Network quality
    val QualityExcellent = Color(0xFF4CAF50)
    val QualityGood      = Color(0xFF8BC34A)
    val QualityPoor      = Color(0xFFFF9800)
    val QualityBad       = Color(0xFFF44336)

    // Text
    val TextPrimary   = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xB3FFFFFF)
    val TextTertiary  = Color(0x66FFFFFF)

    // Control button states
    val ButtonNormal  = Color(0x33FFFFFF)
    val ButtonActive  = Color(0xFF4FC3F7)
    val ButtonDanger  = Color(0xFFFF6B6B)
    val ButtonRecord  = Color(0xFFFF4444)
}

object CallDimens {
    // Control sizes
    const val SmallButtonSize    = 44
    const val MediumButtonSize   = 52
    const val LargeButtonSize    = 64
    const val EndCallButtonSize  = 72

    // Radii
    const val ButtonRadius  = 50 // fully rounded
    const val PanelRadius   = 24
    const val CardRadius    = 16

    // Elevation / blur
    const val GlassBlur     = 20
}
