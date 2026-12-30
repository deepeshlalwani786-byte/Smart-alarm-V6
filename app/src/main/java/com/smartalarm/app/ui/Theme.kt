package com.smartalarm.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartalarm.app.data.AppThemePalette
import com.smartalarm.app.data.ThemeMode
import com.smartalarm.app.data.UserSettings
import kotlin.math.abs

data class SmartAlarmPaletteColors(
    val primary: Color = Color(0xFF0084E8),
    val primaryDark: Color = Color(0xFF0068C9),
    val primaryContainer: Color = Color(0xFFD6ECFF),
    val canvasBg: Color = Color(0xFFEEF3F8),
    val cardBg: Color = Color(0xFFFFFFFF),
    val textPrimary: Color = Color(0xFF1A202C),
    val textSecondary: Color = Color(0xFF64748B),
    val coralAccent: Color = Color(0xFFEF5350),
    val waterCyan: Color = Color(0xFF00A8E8),
    val emeraldSuccess: Color = Color(0xFF10B981),
    val divider: Color = Color(0xFFF1F5F9),
    val isDark: Boolean = false
)

val LocalSmartAlarmColors = compositionLocalOf { SmartAlarmPaletteColors() }
val LocalUserSettings = compositionLocalOf { UserSettings() }

// Exact v5.0 color token names — react dynamically to Dark Mode & Theme Palette!
val GalarmBlue: Color
    @Composable @ReadOnlyComposable get() = LocalSmartAlarmColors.current.primary

val GalarmBlueDark: Color
    @Composable @ReadOnlyComposable get() = LocalSmartAlarmColors.current.primaryDark

val GalarmPrimaryContainer: Color
    @Composable @ReadOnlyComposable get() = LocalSmartAlarmColors.current.primaryContainer

val GalarmCanvasBg: Color
    @Composable @ReadOnlyComposable get() = LocalSmartAlarmColors.current.canvasBg

val GalarmCardWhite: Color
    @Composable @ReadOnlyComposable get() = LocalSmartAlarmColors.current.cardBg

val GalarmTextPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalSmartAlarmColors.current.textPrimary

val GalarmTextSecondary: Color
    @Composable @ReadOnlyComposable get() = LocalSmartAlarmColors.current.textSecondary

val GalarmCoralAccent: Color
    @Composable @ReadOnlyComposable get() = LocalSmartAlarmColors.current.coralAccent

val WaterCyanAccent: Color
    @Composable @ReadOnlyComposable get() = LocalSmartAlarmColors.current.waterCyan

val EmeraldSuccess: Color
    @Composable @ReadOnlyComposable get() = LocalSmartAlarmColors.current.emeraldSuccess

val GalarmDividerColor: Color
    @Composable @ReadOnlyComposable get() = LocalSmartAlarmColors.current.divider

@Composable
fun SmartAlarmTheme(
    settings: UserSettings = UserSettings(),
    content: @Composable () -> Unit
) {
    val isDark = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette: AppThemePalette = settings.themePalette
    val primary = Color(palette.primaryHex)
    val primaryDark = Color(palette.primaryDarkHex)
    val lightContainer = Color(palette.containerLightHex)

    val colors = if (isDark) {
        SmartAlarmPaletteColors(
            primary = primary,
            primaryDark = primaryDark,
            primaryContainer = primary.copy(alpha = 0.24f),
            canvasBg = Color(0xFF0E141B),
            cardBg = Color(0xFF18212C),
            textPrimary = Color(0xFFF1F5F9),
            textSecondary = Color(0xFF94A3B8),
            coralAccent = Color(0xFFF87171),
            waterCyan = Color(0xFF38BDF8),
            emeraldSuccess = Color(0xFF34D399),
            divider = Color(0xFF263241),
            isDark = true
        )
    } else {
        SmartAlarmPaletteColors(
            primary = primary,
            primaryDark = primaryDark,
            primaryContainer = lightContainer,
            canvasBg = Color(0xFFEEF3F8),
            cardBg = Color(0xFFFFFFFF),
            textPrimary = Color(0xFF1A202C),
            textSecondary = Color(0xFF64748B),
            coralAccent = Color(0xFFEF5350),
            waterCyan = Color(0xFF00A8E8),
            emeraldSuccess = Color(0xFF10B981),
            divider = Color(0xFFF1F5F9),
            isDark = false
        )
    }

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = colors.primary,
            onPrimary = Color.White,
            primaryContainer = colors.primaryContainer,
            onPrimaryContainer = Color.White,
            secondary = colors.primary,
            onSecondary = Color.White,
            background = colors.canvasBg,
            onBackground = colors.textPrimary,
            surface = colors.cardBg,
            onSurface = colors.textPrimary,
            surfaceVariant = Color(0xFF243040),
            onSurfaceVariant = colors.textSecondary,
            error = colors.coralAccent
        )
    } else {
        lightColorScheme(
            primary = colors.primary,
            onPrimary = Color.White,
            primaryContainer = colors.primaryContainer,
            onPrimaryContainer = colors.primaryDark,
            secondary = colors.primary,
            onSecondary = Color.White,
            background = colors.canvasBg,
            onBackground = colors.textPrimary,
            surface = colors.cardBg,
            onSurface = colors.textPrimary,
            surfaceVariant = Color(0xFFE2E8F0),
            onSurfaceVariant = colors.textSecondary,
            error = colors.coralAccent
        )
    }

    CompositionLocalProvider(
        LocalSmartAlarmColors provides colors,
        LocalUserSettings provides settings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}

fun categoryAccentColor(categoryName: String): Color {
    return when (categoryName.trim().lowercase()) {
        "personal" -> Color(0xFF0084E8)
        "work" -> Color(0xFFF59E0B)
        "family" -> Color(0xFF10B981)
        "anniversary" -> Color(0xFFEC4899)
        else -> {
            val palette = listOf(
                Color(0xFF8B5CF6),
                Color(0xFF06B6D4),
                Color(0xFFF97316),
                Color(0xFF14B8A6),
                Color(0xFF6366F1)
            )
            palette[abs(categoryName.lowercase().hashCode()) % palette.size]
        }
    }
}

@Composable
fun ActionableEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(GalarmPrimaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = GalarmBlue,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = GalarmTextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            fontSize = 14.sp,
            color = GalarmTextSecondary,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = GalarmBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(actionLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
