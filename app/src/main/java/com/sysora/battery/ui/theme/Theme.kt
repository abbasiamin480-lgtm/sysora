package com.sysora.battery.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sysora.battery.data.model.AppThemeMode

private val SysoraGold = Color(0xFFF5B400)
private val SysoraGoldDeep = Color(0xFFC48B00)
private val SysoraCyan = Color(0xFF22D3EE)
private val SysoraCyanDeep = Color(0xFF0891B2)
private val SysoraEmerald = Color(0xFF22C55E)
private val SysoraEmeraldDeep = Color(0xFF16A34A)
private val SysoraAmber = Color(0xFFF59E0B)
private val SysoraRed = Color(0xFFEF4444)
private val SysoraRedDeep = Color(0xFFDC2626)

private val DarkColorScheme = darkColorScheme(
    primary = SysoraGold,
    onPrimary = Color(0xFF1A1300),
    primaryContainer = Color(0xFF332600),
    onPrimaryContainer = Color(0xFFFFE08A),
    secondary = SysoraCyan,
    onSecondary = Color(0xFF002026),
    secondaryContainer = Color(0xFF0A2E36),
    onSecondaryContainer = Color(0xFFB5F4FF),
    tertiary = SysoraEmerald,
    onTertiary = Color(0xFF00220C),
    background = Color(0xFF090B0E),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF10141B),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF171D26),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF26303F),
    error = SysoraRed,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = SysoraGoldDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFF3CC),
    onPrimaryContainer = Color(0xFF3D2A00),
    secondary = SysoraCyanDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F7FA),
    onSecondaryContainer = Color(0xFF003640),
    tertiary = SysoraEmeraldDeep,
    onTertiary = Color.White,
    background = Color(0xFFF4F6F9),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEAEFF5),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFD6DEE8),
    error = SysoraRedDeep,
    onError = Color.White
)

@Immutable
data class SysoraStatusColors(
    val healthy: Color,
    val charging: Color,
    val fastCharge: Color,
    val superFastCharge: Color,
    val warning: Color,
    val critical: Color,
    val gaugeTrack: Color,
    val cardBorder: Color
)

private val DarkStatusColors = SysoraStatusColors(
    healthy = SysoraEmerald,
    charging = SysoraCyan,
    fastCharge = SysoraGold,
    superFastCharge = Color(0xFFFF7A00),
    warning = SysoraAmber,
    critical = SysoraRed,
    gaugeTrack = Color(0xFF1E2633),
    cardBorder = Color(0xFF232C3B)
)

private val LightStatusColors = SysoraStatusColors(
    healthy = SysoraEmeraldDeep,
    charging = SysoraCyanDeep,
    fastCharge = SysoraGoldDeep,
    superFastCharge = Color(0xFFEA580C),
    warning = Color(0xFFD97706),
    critical = SysoraRedDeep,
    gaugeTrack = Color(0xFFE2E8F0),
    cardBorder = Color(0xFFDDE4EE)
)

val LocalSysoraStatusColors = staticCompositionLocalOf { DarkStatusColors }

private val SysoraTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 36.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold
    )
)

@Composable
fun SysoraTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
    }

    val colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme
    val statusColors = if (useDarkTheme) DarkStatusColors else LightStatusColors

    CompositionLocalProvider(LocalSysoraStatusColors provides statusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SysoraTypography,
            content = content
        )
    }
}
