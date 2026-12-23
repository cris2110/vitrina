package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class VitrinaGlassTokens(
    val isDark: Boolean,
    val baseBackground: Color,
    val glass1Fill: Color,
    val glass2Fill: Color,
    val glass3Fill: Color,
    val glassBorder: Color,
    val innerHighlight: Color,
    val coralShadow: Color,
    val goldAccent: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val whatsAppAccent: Color,
)

private val LightGlassTokens = VitrinaGlassTokens(
    isDark = false,
    baseBackground = VitrinaBgLight,
    glass1Fill = Color(0x9EFFFFFF), // ~62% opaco para contraste AA limpio
    glass2Fill = Color(0xC8FFFFFF), // ~78% opaco para barras y tab bar
    glass3Fill = Color(0xEBFFFFFF), // ~92% opaco para hojas y modales
    glassBorder = Color(0x99FFFFFF),
    innerHighlight = Color(0xB8FFFFFF),
    coralShadow = Color(0x22E2482A),
    goldAccent = VitrinaGoldLight,
    success = VitrinaSuccessLight,
    warning = VitrinaWarningLight,
    error = VitrinaErrorLight,
    textPrimary = VitrinaTextPrimaryLight,
    textSecondary = VitrinaTextSecondaryLight,
    whatsAppAccent = WhatsAppGreenDark,
)

private val DarkGlassTokens = VitrinaGlassTokens(
    isDark = true,
    baseBackground = VitrinaBgDark,
    glass1Fill = Color(0xD4261C1B), // ~83% opaco, claramente separado del fondo oscuro
    glass2Fill = Color(0xE62E2221), // ~90% opaco para barras y tab bar flotante
    glass3Fill = Color(0xFA231A19), // ~98% opaco para hojas, diálogos y modales
    glassBorder = Color(0x3DFFFFFF),
    innerHighlight = Color(0x47FFFFFF),
    coralShadow = Color(0x52000000),
    goldAccent = VitrinaGoldDark,
    success = VitrinaSuccessDark,
    warning = VitrinaWarningDark,
    error = VitrinaErrorDark,
    textPrimary = VitrinaTextPrimaryDark,
    textSecondary = VitrinaTextSecondaryDark,
    whatsAppAccent = Color(0xFF5AE591),
)

val LocalVitrinaGlass = staticCompositionLocalOf { LightGlassTokens }

private val VitrinaLightColorScheme = lightColorScheme(
    primary = VitrinaCoralLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5DD),
    onPrimaryContainer = VitrinaCoralDeepLight,
    secondary = VitrinaGoldLight,
    onSecondary = VitrinaTextPrimaryLight,
    secondaryContainer = Color(0xFFFFF1CC),
    onSecondaryContainer = Color(0xFF5F4100),
    tertiary = VitrinaSuccessLight,
    onTertiary = Color.White,
    background = VitrinaBgLight,
    onBackground = VitrinaTextPrimaryLight,
    surface = Color(0xFFFFF9F6),
    onSurface = VitrinaTextPrimaryLight,
    surfaceVariant = Color(0xFFF6E6E0),
    onSurfaceVariant = VitrinaTextSecondaryLight,
    outline = Color(0xFFE3C8C0),
    outlineVariant = Color(0xFFF0DDD6),
    error = VitrinaErrorLight,
    onError = Color.White,
)

private val VitrinaDarkColorScheme = darkColorScheme(
    primary = VitrinaCoralDark,
    onPrimary = Color(0xFF240903),
    primaryContainer = Color(0xFF5B2218),
    onPrimaryContainer = Color(0xFFFFDED6),
    secondary = VitrinaGoldDark,
    onSecondary = Color(0xFF281B00),
    secondaryContainer = Color(0xFF4D3700),
    onSecondaryContainer = Color(0xFFFFE5A6),
    tertiary = VitrinaSuccessDark,
    onTertiary = Color(0xFF002111),
    background = VitrinaBgDark,
    onBackground = VitrinaTextPrimaryDark,
    surface = Color(0xFF1D1514),
    onSurface = VitrinaTextPrimaryDark,
    surfaceVariant = Color(0xFF3B2927),
    onSurfaceVariant = VitrinaTextSecondaryDark,
    outline = Color(0xFF7A5B55),
    outlineVariant = Color(0xFF4E3834),
    error = VitrinaErrorDark,
    onError = Color(0xFF2B040B),
)

val VitrinaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun VitrinaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) VitrinaDarkColorScheme else VitrinaLightColorScheme
    val glassTokens = if (darkTheme) DarkGlassTokens else LightGlassTokens

    CompositionLocalProvider(LocalVitrinaGlass provides glassTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VitrinaTypography,
            shapes = VitrinaShapes,
            content = content
        )
    }
}
