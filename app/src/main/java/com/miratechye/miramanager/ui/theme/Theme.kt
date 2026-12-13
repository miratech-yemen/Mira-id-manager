package com.miratechye.miramanager.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.miratechye.miramanager.R

val ObsidianBg = Color(0xFF070B14)
val ObsidianSurface = Color(0xFF0F172A)
val ObsidianCard = Color(0xFF162033)
val GoldPrimary = Color(0xFFD4AF37)
val GoldSoft = Color(0xFFF6D365)
val EmeraldOk = Color(0xFF10B981)
val AmberWarn = Color(0xFFF59E0B)
val CrimsonErr = Color(0xFFEF4444)
val TextPrimary = Color(0xFFF8FAFC)
val TextMuted = Color(0xFF94A3B8)

private val ManagerDarkScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = Color(0xFF0A101D),
    secondary = EmeraldOk,
    onSecondary = Color.White,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextMuted,
    error = CrimsonErr,
    outline = Color(0xFF334155)
)

private val KufiFontFamily = FontFamily(
    Font(R.font.noto_kufi_regular, FontWeight.Normal),
    Font(R.font.noto_kufi_bold, FontWeight.Bold)
)

private val ManagerTypography = Typography().let { base ->
    base.copy(
        headlineMedium = base.headlineMedium.copy(fontFamily = KufiFontFamily),
        titleLarge = base.titleLarge.copy(fontFamily = KufiFontFamily),
        titleMedium = base.titleMedium.copy(fontFamily = KufiFontFamily),
        titleSmall = base.titleSmall.copy(fontFamily = KufiFontFamily),
        bodyLarge = base.bodyLarge.copy(fontFamily = KufiFontFamily),
        bodyMedium = base.bodyMedium.copy(fontFamily = KufiFontFamily),
        bodySmall = base.bodySmall.copy(fontFamily = KufiFontFamily),
        labelLarge = base.labelLarge.copy(fontFamily = KufiFontFamily),
        labelMedium = base.labelMedium.copy(fontFamily = KufiFontFamily),
        labelSmall = base.labelSmall.copy(fontFamily = KufiFontFamily)
    )
}

@Composable
fun MiraManagerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ManagerDarkScheme,
        typography = ManagerTypography,
        content = content
    )
}
